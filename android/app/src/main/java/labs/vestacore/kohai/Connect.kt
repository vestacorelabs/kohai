package labs.vestacore.kohai

import android.content.Context
import android.content.RestrictionsManager
import android.net.Uri
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Ways to reach the server without typing its address (from the easiest:
 * 1. managed configuration: the organization's device management sets server_url (and cert_sha256, lock_server)
 *    for the work profile, and the app opens on the sign-in page;
 * 2. a setup link or QR, kohai://setup?s=<site>&fp=<certificate>, from "My settings" on the site or the welcome email;
 * 3. a server on the same network, announced by its machine as _kohai._tcp (mDNS);
 * 4. a work email: the app tries kohai.<the email's domain>.
 * The fingerprint that comes with 1 and 2 is pinned, so the "unknown certificate" question does not come up.
 * A link pins only a server the phone has no pin for yet: it never replaces a pin that stands. A link in a message
 * could otherwise swap the certificate of the person's own server for someone else's, with no question. A changed
 * certificate brings the usual fingerprint question instead. Device management (1) may replace it.
 */
object Connect {
    data class Found(val name: String, val server: String, val fp: String, val kind: String)

    /** Saves the server (and pins its certificate). Returns the normalized address, or null when it is not one. */
    fun use(server: String, fp: String?, typed: Boolean? = null, replacePin: Boolean = false): String? {
        val s = normalizeServer(server) ?: return null
        val pr = Prefs(KohaiApp.ctx)
        if (typed != null) pr.typed = typed else if (!Net.base.equals(s, ignoreCase = true)) pr.typed = false
        val host = authority(Uri.parse(s))
        if (!fp.isNullOrBlank() && Regex("^([0-9A-F]{2}:){31}[0-9A-F]{2}$").matches(fp.uppercase()) &&
            (replacePin || pr.pin(host) == null))
            Net.accept(host, fp.uppercase())
        if (!Net.base.equals(s, ignoreCase = true)) Net.forgetSession()
        Prefs(KohaiApp.ctx).server = s
        return s
    }

    /** kohai://setup?s=...&fp=... */
    fun fromLink(u: Uri): String? = if (u.scheme == "kohai" && u.host == "setup") use(u.getQueryParameter("s") ?: "", u.getQueryParameter("fp")) else null

    class Managed(val server: String, val fp: String, val locked: Boolean)

    fun managed(ctx: Context): Managed? = try {
        val b = (ctx.getSystemService(Context.RESTRICTIONS_SERVICE) as RestrictionsManager).applicationRestrictions
        val s = b.getString("server_url")?.trim().orEmpty()
        if (s.isEmpty()) null else Managed(s, b.getString("cert_sha256")?.trim().orEmpty(), b.getBoolean("lock_server", false))
    } catch (e: Exception) { null }

    /** Applies the managed configuration when there is one. true: the server is set by the organization. */
    fun applyManaged(ctx: Context): Boolean {
        val m = managed(ctx) ?: return false
        val s = normalizeServer(m.server) ?: return false
        // the person is on the public network the organization links to, with the organization waiting beside it
        if (!m.locked && Twin.org?.optString("server").equals(s, ignoreCase = true)) return false
        if (!Net.base.equals(s, ignoreCase = true) || m.fp.isNotEmpty()) use(s, m.fp, replacePin = true)
        return m.locked
    }

    /** A work email: kohai.<domain> is where an organization points its Kohai (Settings, server, on the site). */
    fun fromEmail(text: String): String? {
        val at = text.trim().substringAfterLast('@', "")
        if (at.isEmpty() || !at.contains('.')) return null
        return "https://kohai.${at.lowercase()}"
    }
}

/** The Kohai servers that announce themselves on this network, while the screen is open. */
@Composable
fun rememberFound(): List<Connect.Found> {
    val ctx = LocalContext.current
    val list = remember { mutableStateListOf<Connect.Found>() }
    DisposableEffect(Unit) {
        val nsd = ctx.getSystemService(Context.NSD_SERVICE) as NsdManager
        val queue = ArrayDeque<NsdServiceInfo>()
        var busy = false
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        fun next() {
            if (busy) return
            val s = queue.removeFirstOrNull() ?: return
            busy = true
            @Suppress("DEPRECATION")
            nsd.resolveService(s, object : NsdManager.ResolveListener {
                override fun onResolveFailed(si: NsdServiceInfo, code: Int) { main.post { busy = false; next() } }
                override fun onServiceResolved(si: NsdServiceInfo) {
                    val txt = si.attributes.mapValues { (_, v) -> v?.let { String(it) } ?: "" }
                    @Suppress("DEPRECATION") val ip = si.host?.hostAddress ?: ""
                    // the name the server is known by, when this network's DNS knows it; otherwise the address it answered from
                    val named = txt["host"].orEmpty()
                    val host = if (named.isNotEmpty() && (named == ip || try { java.net.InetAddress.getByName(named); true } catch (e: Exception) { false })) named else ip
                    val f = Connect.Found(si.serviceName, "https://$host:${si.port}", txt["fp"].orEmpty(), txt["kind"].orEmpty())
                    main.post {
                        if (host.isNotEmpty() && list.none { it.server == f.server }) list.add(f)
                        busy = false; next()
                    }
                }
            })
        }
        val l = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(t: String) {}
            override fun onDiscoveryStopped(t: String) {}
            override fun onStartDiscoveryFailed(t: String, e: Int) {}
            override fun onStopDiscoveryFailed(t: String, e: Int) {}
            override fun onServiceFound(s: NsdServiceInfo) { main.post { queue.add(s); next() } }
            override fun onServiceLost(s: NsdServiceInfo) { main.post { list.removeAll { it.name == s.serviceName } } }
        }
        val started = try { nsd.discoverServices("_kohai._tcp", NsdManager.PROTOCOL_DNS_SD, l); true } catch (e: Exception) { false }
        onDispose { if (started) try { nsd.stopServiceDiscovery(l) } catch (e: Exception) {} }
    }
    return list
}
