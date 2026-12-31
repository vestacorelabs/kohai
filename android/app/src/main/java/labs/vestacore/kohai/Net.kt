package labs.vestacore.kohai

import android.content.Context
import org.conscrypt.Conscrypt
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/** The answer of the server: status, the JSON (or null), and the raw bytes for pictures. */
class Res(val code: Int, val json: JSONObject?, val bytes: ByteArray? = null, val retryAfter: Int = 0) {
    val ok get() = code in 200..299
    /** The server's code (for logic and logs). */
    fun code(): String = json?.optJSONArray("errors")?.optString(0)?.takeIf { it.isNotEmpty() }
        ?: json?.optString("error")?.takeIf { it.isNotEmpty() && !it.startsWith("{") }
        ?: json?.optJSONObject("error")?.optString("key") ?: "http$code"
    /** What went wrong, in words: never a code on the screen. */
    fun err(): String = T.words(code())
}

/** A certificate the phone does not know. The person sees its fingerprint and decides (trust on first use). */
class UnknownCert(val host: String, val sha256: String, val names: List<String> = emptyList()) : IOException("unknown certificate")

/** The certificate is trusted but made for other names.
 *  `names`: the names in the certificate. */
class WrongName(val host: String, val names: List<String>, val sha256: String = "") : IOException("the certificate is for another name")

/**
 * The connection to the organization's server: HttpURLConnection and org.json only, nothing extra to download.
 * The session cookie is kept in the app's private storage. Every request that changes something has the
 * X-Kohai header, as the server requires (CSRF).
 */
object Net {
    private lateinit var prefs: Prefs
    fun init(ctx: Context) { prefs = Prefs(ctx) }

    val base: String get() = prefs.server

    /** Whether the last request to this server got through.
     *  Every request says so, so no extra traffic is needed to know it. */
    val online = androidx.compose.runtime.mutableStateOf(true)

    /** A short check of the server (3 seconds), made when the phone's network changes (a VPN turned off, Wi-Fi lost)
     *  and from the "try again" button. With the VPN off the app stayed "connected" a minute. */
    fun ping(): Boolean {
        if (base.isEmpty()) return true
        fun once(ms: Int) = try {
            val c = open(base.trimEnd('/') + "/api/kind"); c.connectTimeout = ms; c.readTimeout = ms
            try { c.responseCode !in 502..504 } finally { c.disconnect() }
        } catch (e: Exception) { e is UnknownCert || e is SSLHandshakeException }
        // one slow answer is not "no connection":
        // a second, longer try before the screen is shown
        val ok = once(3_000) || once(8_000)
        online.value = ok
        lastPing = System.currentTimeMillis()
        return ok
    }
    @Volatile private var lastPing = 0L

    private var watching = false
    private val pinger = java.util.concurrent.Executors.newSingleThreadScheduledExecutor()
    private var next: java.util.concurrent.ScheduledFuture<*>? = null
    /** Listens to the phone's network: no network at all = offline at once; any change = one short check. */
    fun watch(ctx: Context) {
        if (watching) return; watching = true
        val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java) ?: return
        fun check(delayMs: Long) { synchronized(this) { next?.cancel(false); next = pinger.schedule({ ping() }, delayMs, java.util.concurrent.TimeUnit.MILLISECONDS) } }
        try {
            cm.registerDefaultNetworkCallback(object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(n: android.net.Network) = check(400)
                override fun onLost(n: android.net.Network) { if (cm.activeNetwork == null) online.value = false; check(400) }
                // a VPN changes its link's details every few seconds: a check at most every 20 seconds for that
                override fun onLinkPropertiesChanged(n: android.net.Network, lp: android.net.LinkProperties) {
                    if (System.currentTimeMillis() - lastPing > 20_000) check(400) }
            })
        } catch (e: Exception) { }
    }

    private val systemTm: X509TrustManager by lazy {
        val f = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        f.init(null as KeyStore?)
        f.trustManagers.filterIsInstance<X509TrustManager>().first()
    }

    /** TLS for every connection the app makes: the Conscrypt library inside the app (not the phone's), with the
     *  post-quantum hybrid key exchange only, X25519MLKEM768 (ML-KEM-768 from FIPS 203 with X25519). A connection
     *  recorded today cannot be opened later with a quantum computer, and a server that offers only the classical
     *  exchange is refused. The provider is the app's own and is not installed for the whole process, so the Keystore
     *  keeps using the phone's provider. A processor the library has no build for: the
     *  phone's TLS, which offers the hybrid by default from Android 17. */
    private val pqProvider: java.security.Provider? by lazy {
        try { if (Conscrypt.isAvailable()) Conscrypt.newProvider() else null } catch (e: Throwable) { null }
    }
    val postQuantum: Boolean get() = pqProvider != null

    fun tls(tm: X509TrustManager): SSLSocketFactory {
        val p = pqProvider
        val ctx = if (p != null) SSLContext.getInstance("TLS", p) else SSLContext.getInstance("TLS")
        ctx.init(null, arrayOf(tm), null)
        return ctx.socketFactory.also { if (p != null) Conscrypt.setNamedGroups(it, arrayOf("X25519MLKEM768")) }
    }

    fun fingerprint(c: X509Certificate): String =
        MessageDigest.getInstance("SHA-256").digest(c.encoded).joinToString(":") { "%02X".format(it) }

    /** Trusts what the phone trusts, or the one certificate the person accepted for this host. */
    private fun tmFor(host: String) = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = systemTm.checkClientTrusted(chain, authType)
        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
            try { systemTm.checkServerTrusted(chain, authType) } catch (e: CertificateException) {
                val fp = fingerprint(chain[0])
                if (prefs.pin(host) != fp) throw CertificateException("pin:$fp")
            }
        }
        override fun getAcceptedIssuers(): Array<X509Certificate> = systemTm.acceptedIssuers
    }

    private val factories = HashMap<String, SSLSocketFactory>()
    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        if (c is HttpsURLConnection) {
            val host = authority(android.net.Uri.parse(url))
            val pin = prefs.pin(host)
            // one factory per server and pin, kept: a new one for every request meant a new connection and a full
            // handshake (post-quantum) for each picture, and several at once timed out (pictures that came
            // only after a minute or two). With one factory the connections are reused.
            c.sslSocketFactory = synchronized(factories) { factories.getOrPut(host + "|" + (pin ?: "")) { tls(tmFor(host)) } }
            if (pin != null) {
                // a pinned local certificate is often made for an address, not a name: the pin is the check.
                // Only the pinned certificate itself skips the name check, not any certificate the phone trusts
                // (before, a valid certificate for another name passed here once the host had a pin).
                val def = HttpsURLConnection.getDefaultHostnameVerifier()
                c.hostnameVerifier = HostnameVerifier { h, s ->
                    def.verify(h, s) || (h == c.url.host && try {
                        (s.peerCertificates.firstOrNull() as? X509Certificate)?.let { fingerprint(it) } == pin
                    } catch (e: Exception) { false })
                }
            }
        }
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        c.instanceFollowRedirects = false
        // the session goes only to the server it belongs to: not to a server that is only being asked who it is, and not
        // to the one the person has just moved away from
        synchronized(jarLock) { if (ours(url)) prefs.cookie.takeIf { it.isNotEmpty() }?.let { c.setRequestProperty("Cookie", it) } }
        c.setRequestProperty("X-Kohai", "1")
        // the server counts browser pages of an account and leaves the app out by this mark (the pages inside the
        // app add it in SiteWindow); without it the app's saves were refused while two browser pages were open
        c.setRequestProperty("User-Agent", (System.getProperty("http.agent") ?: "Dalvik/2.1.0") + " KohaiApp/1")
        Device.headers().forEach { (k, v) -> c.setRequestProperty(k, v) }
        c.setRequestProperty("Accept", "application/json")
        return c
    }

    private val jarLock = Any()
    private fun ours(url: String) = base.isNotEmpty() && url.startsWith(base.trimEnd('/') + "/")
    /** The server and its session change together, for the person's other account. Returns the session that was here. */
    fun swapSession(server: String, cookie: String): String = synchronized(jarLock) { val was = prefs.cookie; prefs.server = server; prefs.cookie = cookie; was }
    /** Signs an account that is not the open one out of its server. No answer is needed: the phone has let it go already. */
    fun endSession(server: String, cookie: String) { try {
        val c = open(server.trimEnd('/') + "/api/auth/logout"); c.requestMethod = "POST"; c.setRequestProperty("Cookie", cookie)
        try { c.responseCode } finally { c.disconnect() } } catch (e: Exception) {} }

    private fun keepCookie(c: HttpURLConnection) = synchronized(jarLock) {
        if (!ours(c.url.toString())) return@synchronized
        // the header name in any case (uvicorn sends "set-cookie"; the JVM's map is case-sensitive, Android's is not)
        c.headerFields.entries.filter { it.key?.equals("Set-Cookie", true) == true }.flatMap { it.value }.forEach { line ->
            val pair = line.substringBefore(";").trim()
            val name = pair.substringBefore("=")
            if (name.isEmpty()) return@forEach
            val gone = line.contains("Max-Age=0", true) || pair.endsWith("=") || pair.endsWith("=\"\"")
            val jar = prefs.cookie.split("; ").filter { it.isNotEmpty() && it.substringBefore("=") != name }.toMutableList()
            if (!gone) jar.add(pair)
            prefs.cookie = jar.joinToString("; ")
        }
    }

    private fun readAll(c: HttpURLConnection): ByteArray {
        val s = try { c.inputStream } catch (e: IOException) { c.errorStream } ?: return ByteArray(0)
        return s.use { inp -> ByteArrayOutputStream().also { inp.copyTo(it) }.toByteArray() }
    }

    /** A video as the body of the request (POST /api/upload/video), streamed, with how much went out so far. */
    fun uploadVideo(input: java.io.InputStream, size: Long, name: String, progress: (Int) -> Unit): Res {
        val c = open(base.trimEnd('/') + "/api/upload/video")
        try {
            c.requestMethod = "POST"; c.doOutput = true
            c.readTimeout = 600_000
            c.setRequestProperty("Content-Type", "application/octet-stream")
            c.setRequestProperty("X-File-Name", java.net.URLEncoder.encode(name, "UTF-8"))
            if (size > 0) c.setFixedLengthStreamingMode(size) else c.setChunkedStreamingMode(256 * 1024)
            c.outputStream.use { out ->
                val buf = ByteArray(256 * 1024); var sent = 0L; var last = -1
                while (true) { val n = input.read(buf); if (n < 0) break; out.write(buf, 0, n); sent += n
                    if (size > 0) { val p = (sent * 100 / size).toInt(); if (p != last) { last = p; progress(p) } } }
            }
            val code = c.responseCode; keepCookie(c)
            val bytes = readAll(c)
            return Res(code, try { JSONObject(String(bytes)) } catch (e: Exception) { null })
        } finally { input.close(); c.disconnect() }
    }

    private fun call(path: String, method: String, body: JSONObject?, raw: Boolean = false, server: String = base): Res {
        if (Repo.moved()) throw IOException("the other account is open now")
        val c = open(server.trimEnd('/') + path)
        try {
            c.requestMethod = method
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                c.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = c.responseCode
            // a gateway error on one route (a proxy's timeout of a slow answer) is checked too, as a failed request
            if (server == base) { if (code in 502..504) { if (online.value) pinger.execute { ping() } } else online.value = true }
            keepCookie(c)
            val bytes = readAll(c)
            val json = if (raw && code in 200..299) null else try { JSONObject(String(bytes)) } catch (e: Exception) { null }
            return Res(code, json, if (raw) bytes else null, c.getHeaderField("Retry-After")?.toIntOrNull() ?: 0)
        } catch (e: SSLPeerUnverifiedException) {
            val (names, fp) = certNames(c.url.protocol + "://" + c.url.authority)
            throw WrongName(c.url.host, names, fp)
        } catch (e: SSLHandshakeException) {
            val pin = generateSequence<Throwable>(e) { it.cause }.mapNotNull { it.message }
                .firstOrNull { it.contains("pin:") }?.substringAfter("pin:")
            if (pin != null) throw UnknownCert(authority(android.net.Uri.parse(server)), pin.take(95))
            throw e
        } catch (e: IOException) {
            // a request that failed (a timeout of one slow answer included) is checked, not believed: the screen comes
            // only when the server really does not answer
            if (server == base && online.value) pinger.execute { ping() }
            throw e
        } finally { c.disconnect() }
    }

    /**
     * Is there a Kohai server at this address? Asked before anything else, with any certificate and without cookies or
     * credentials, so an address that is not Kohai (the router, a printer) never reaches the "unknown certificate"
     * question. Only the answer's shape is
     * read; nothing is trusted or sent because of it.
     */
    fun isKohai(server: String): Boolean = probe(server, "/.well-known/kohai") { it.optString("service") == "kohai" }

    /** The names (DNS and IP) in the server's certificate and its fingerprint, read without trusting or sending anything. */
    fun certNames(server: String): Pair<List<String>, String> = try {
        val c = URL(server.trimEnd('/') + "/.well-known/kohai").openConnection() as HttpsURLConnection
        val any = object : X509TrustManager {
            override fun checkClientTrusted(ch: Array<X509Certificate>, a: String) {}
            override fun checkServerTrusted(ch: Array<X509Certificate>, a: String) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        }
        c.sslSocketFactory = tls(any)
        c.hostnameVerifier = HostnameVerifier { _, _ -> true }
        c.connectTimeout = 4000; c.readTimeout = 4000
        try {
            c.connect()
            val leaf = c.serverCertificates.firstOrNull() as? X509Certificate
            (leaf?.subjectAlternativeNames.orEmpty()
                .filter { (it[0] as? Int) == 2 || (it[0] as? Int) == 7 }.mapNotNull { it[1] as? String }
                .filter { !it.startsWith("*.") && it != "localhost" && !it.endsWith(".local") && it != "127.0.0.1" }) to
                (leaf?.let { fingerprint(it) } ?: "")
        } finally { c.disconnect() }
    } catch (e: Exception) { emptyList<String>() to "" }

    private fun probe(server: String, path: String, ok: (JSONObject) -> Boolean): Boolean = try {
        val c = URL(server.trimEnd('/') + path).openConnection() as HttpURLConnection
        if (c is HttpsURLConnection) {
            val any = object : X509TrustManager {
                override fun checkClientTrusted(ch: Array<X509Certificate>, a: String) {}
                override fun checkServerTrusted(ch: Array<X509Certificate>, a: String) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
            }
            c.sslSocketFactory = tls(any)
            c.hostnameVerifier = HostnameVerifier { _, _ -> true }
        }
        c.connectTimeout = 4000; c.readTimeout = 4000; c.instanceFollowRedirects = false
        try {
            c.responseCode == 200 && ok(JSONObject(String(c.inputStream.use { it.readBytes() }.take(4000).toByteArray())))
        } finally { c.disconnect() }
    } catch (e: Exception) { false }

    fun get(path: String, server: String = base) = call(path, "GET", null, server = server)
    fun post(path: String, body: JSONObject = JSONObject()) = call(path, "POST", body)
    fun bytes(path: String) = call(path, "GET", null, raw = true)
    /** A file as the body of a request (a Word document for /api/import/doc), with the answer as JSON. */
    fun raw(path: String, body: ByteArray, headers: Map<String, String> = emptyMap()): Res {
        val c = open(base.trimEnd('/') + path)
        try {
            c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/octet-stream")
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            c.setFixedLengthStreamingMode(body.size)
            c.outputStream.use { it.write(body) }
            val code = c.responseCode; keepCookie(c)
            return Res(code, try { JSONObject(String(readAll(c))) } catch (e: Exception) { null })
        } finally { c.disconnect() }
    }

    fun accept(host: String, sha256: String) = prefs.setPin(host, sha256)
    fun forgetSession() { prefs.cookie = "" }
    /** Signing out: the session goes, and "do not ask for a code on this device" stays, as in a browser. The server checks
     *  that mark against the person who signs in and against its 30 days. */
    fun leaveSession() = synchronized(jarLock) { prefs.cookie = prefs.cookie.split("; ").filter { it.substringBefore("=").endsWith("inf_device") }.joinToString("; ") }
}
