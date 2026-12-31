package labs.vestacore.kohai

import android.content.Context

/** Small settings kept on the phone, in the app's private storage. */
class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("kohai", Context.MODE_PRIVATE)

    /** https://host[:port] of the organization's server (or of a public network). */
    var server: String
        get() = p.getString("server", "") ?: ""
        set(v) = p.edit().putString("server", v).apply()
    /** The person typed the server's address themselves (not a QR code, a link or a server found on the network).
     *  Only then the screens show the address; the others see the organization's name. */
    /** The organization's name as this server last gave it, for the sign-in screen. */
    fun orgOf(server: String): String = p.getString("org:" + server.lowercase(), "") ?: ""
    fun setOrgOf(server: String, name: String) = p.edit().putString("org:" + server.lowercase(), name).apply()

    var typed: Boolean
        get() = p.getBoolean("typed", false)
        set(v) = p.edit().putBoolean("typed", v).apply()
    /** The session cookie, encrypted with the phone's Keystore (Vault). A phone where that does not work keeps it
     *  in memory only. */
    var cookie: String
        get() {
            val stored = p.getString("cookie", "") ?: ""
            if (stored.isEmpty()) return Vault.cookieInMemory()
            return Vault.openString(stored)
        }
        set(v) {
            val sealed = Vault.keepCookie(v)
            if (sealed != null) p.edit().putString("cookie", sealed).apply() else p.edit().remove("cookie").apply()
        }
    /** The other account of the person on this phone (Twin), sealed like the session: it holds a session too. */
    var twin: String
        get() = p.getString("twin", "")!!.let { if (it.isEmpty()) memTwin else Vault.openOther(it) }
        set(v) { memTwin = v; val sealed = Vault.sealString(v); if (sealed.isNullOrEmpty()) p.edit().remove("twin").apply() else p.edit().putString("twin", sealed).apply() }
    /** Which of the two folders holds the account that is open now ("" or "2"). */
    var slot: String
        get() = p.getString("slot", "") ?: ""
        set(v) = p.edit().putString("slot", v).apply()
    /** The last notification number already shown, for /api/notes?after= */
    var lastNote: Int
        get() = p.getInt("lastNote", 0)
        set(v) = p.edit().putInt("lastNote", v).apply()
    /** Asked for the notification permission once, at the first notification (Android 13 and up). */
    var askedNotify: Boolean
        get() = p.getBoolean("askedNotify", false)
        set(v) = p.edit().putBoolean("askedNotify", v).apply()

    /** device, light or dark: the account's mode, kept for the screens before signing in */
    var theme: String
        get() = (p.getString("theme", "device") ?: "device").let { if (it == "system") "device" else it }
        set(v) = p.edit().putString("theme", v).apply()
    /** he or en: the last account's language, kept for the screens before signing in, as the site keeps it after
     *  signing out. Empty: the phone's. */
    var lang: String
        get() = p.getString("lang", "") ?: ""
        set(v) = p.edit().putString("lang", v).apply()
    /** "Motion: reduced", kept for the screens before signing in, like the look. */
    var still: Boolean
        get() = p.getBoolean("still", false)
        set(v) = p.edit().putBoolean("still", v).apply()
    /** material, fluent, nothing or liquid: the account's look, kept for the screens before signing in */
    var look: String
        get() = p.getString("look", "material") ?: "material"
        set(v) = p.edit().putString("look", v).apply()
    /** The steps of a guide this person ticked on the phone (only here, like a pencil mark). */
    fun doneSteps(post: String): Set<Int> = p.getString("steps:$post", "")!!.split(',').mapNotNull { it.toIntOrNull() }.toSet()
    fun setDoneSteps(post: String, s: Set<Int>) = p.edit().putString("steps:$post", s.sorted().joinToString(",")).apply()

    /** The accepted certificate of a server, by its name and port: an organization and a public network on one machine
     *  have a certificate each. A pin kept by the name alone (before the port was part of it) still counts. */
    fun pin(host: String): String? = p.getString("pin:$host", null) ?: if (host.contains(':')) p.getString("pin:" + host.substringBeforeLast(':'), null) else null
    fun setPin(host: String, fp: String) = p.edit().putString("pin:$host", fp).apply()

    private companion object { @Volatile var memTwin = "" }
}
