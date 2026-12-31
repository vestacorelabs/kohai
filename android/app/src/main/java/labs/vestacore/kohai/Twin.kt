package labs.vestacore.kohai

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * The person's second account on this phone: the public network's for someone signed in to an organization, and the
 * organization's while the public network is open. On the site these are two addresses in one browser, each with its own
 * sign-in; here the app keeps both sign-ins and moves between them.
 *
 * What waits is one sealed record: the server's address, its session, and whose it is. Each account's content is in a
 * folder of its own (Prefs.slot), so nothing of one is ever read, shown or sent with the other. The two servers never
 * talk to each other, as with the site: the link goes through the phone only.
 *
 * The public sign-in belongs to the organization account it was made from. Someone else who signs in to the
 * organization on the same phone does not get it, and signing out of the organization ends it.
 */
object Twin {
    private var loaded = false
    private var rec by mutableStateOf<JSONObject?>(null)

    private fun read(): JSONObject? {
        if (!loaded) { loaded = true; rec = Prefs(KohaiApp.ctx).twin.takeIf { it.isNotEmpty() }?.let { try { JSONObject(it) } catch (e: Exception) { null } } }
        // kept for the server that is open now: after moving to another server altogether it is nobody's
        return rec?.takeIf { it.optString("mate").equals(Net.base, ignoreCase = true) }
    }
    private fun write(j: JSONObject?) { loaded = true; rec = j; Prefs(KohaiApp.ctx).twin = j?.toString() ?: "" }

    /** The organization that waits while the public network is open. */
    val org: JSONObject? get() = if (Repo.isPublic || !Repo.signedIn) read()?.takeIf { it.optString("kind") == "org" } else null
    /** The public sign-in that waits, for this organization account and this public address. */
    private fun public(url: String): JSONObject? = read()?.takeIf { it.optString("kind") == "public" && it.optString("owner") == Repo.me && it.optString("server").equals(url, ignoreCase = true) }
    fun isServer(s: String): Boolean = read()?.let { it.optString("server").equals(s, ignoreCase = true) && (it.optString("kind") == "org" || it.optString("owner") == Repo.me) } == true

    /** Where the organization's settings say its public network is, or null. */
    fun publicUrl(): String? = if (Repo.isPublic) null else normalizeServer(Repo.D.optJSONObject("org")?.optString("pubUrl")?.takeIf { it != "null" }.orEmpty())
    /** The site offers the public network to people of the organization (showSpaces), once it has an address. */
    fun offered(st: AppState): Boolean = !st.serverLocked && Repo.signedIn && !Repo.isPublic && publicUrl() != null && (Repo.meUser()?.optJSONArray("units")?.length() ?: 0) > 0

    /** Opens the other account: this one is put aside whole and the other takes its place, with no moment in between. */
    private fun move(to: JSONObject) {
        val p = Prefs(KohaiApp.ctx)
        Repo.swap {
            val here = JSONObject().put("server", Net.base).put("note", p.lastNote).put("typed", p.typed)
                .put("kind", if (to.optString("kind") == "org") "public" else "org").put("mate", to.optString("server"))
                .put("name", if (Repo.isPublic) "" else Repo.orgName(T.lang)).put("owner", if (to.optString("kind") == "org") to.optString("owner") else Repo.me)
            here.put("cookie", Net.swapSession(to.optString("server"), to.optString("cookie")))
            p.lastNote = to.optInt("note"); p.typed = to.optBoolean("typed"); p.slot = if (p.slot.isEmpty()) "2" else ""
            write(here)
        }
    }

    fun toPublic(url: String) {
        val w = public(url)
        if (w == null) forget()   // somebody else's, or another public network's
        move(w ?: JSONObject().put("server", url).put("kind", "public"))
    }
    fun toOrg(): Boolean { move(org ?: return false); return true }

    /* The trip of linking: the organization's one-time value goes with the person to the public sign-in and back. */
    fun startTrip(state: String) { rec?.let { write(it.put("trip", JSONObject().put("s", state).put("at", System.currentTimeMillis()))) } }
    val trip: String? get() = org?.optJSONObject("trip")?.takeIf { System.currentTimeMillis() - it.optLong("at") < 15 * 60_000 }?.optString("s")
    fun endTrip() { rec?.let { it.remove("trip"); write(it) } }

    /** The other account is let go on this phone: its content is deleted and its server is told that the session ended. */
    fun forget() {
        if (!loaded) read()
        val was = rec
        write(null); Repo.wipeOther()
        if (was != null && was.optString("cookie").isNotEmpty()) kotlin.concurrent.thread { Net.endSession(was.optString("server"), was.optString("cookie")) }
    }
    /** After signing in to an organization: a public sign-in kept for someone else goes away before anything is shown. */
    fun checkOwner() { if (!Repo.isPublic && (read() == null || rec?.optString("owner") != Repo.me)) { if (rec != null) forget() } }
}

/** A name inside a sentence of the other language keeps its place: without this a Hebrew name turned the numbers after it around. */
fun isolated(name: String): String = "\u2068$name\u2069"

fun authority(u: Uri): String = u.host.orEmpty() + (if (u.port > 0) ":${u.port}" else "")

/** After an account was changed for the other one: nothing of the first stays on the screen, then the other's own news. */
suspend fun AppState.opened() {
    unread = 0; notesEmpty = true; homeSeed = null; noteDetail = null; leaveGuard = null
    Find.forget(); Sem.forget(); forgetPics(); Repo.seed = null; Repo.stickerSeed = null; Repo.assignSeed = null
    Net.online.value = true; offline = false
    reset(if (Repo.signedIn) Screen.Main() else Screen.Login)
    changed()
    if (Repo.signedIn) sync()
}

/** "Public" on the site: to the linked account, or first to linking one. */
suspend fun AppState.goPublic(link: Boolean) {
    val url = Twin.publicUrl() ?: run { snack.showSnackbar(T["srv.bad"]); return }
    certRetry = { ui?.launch { goPublic(link) } }
    // the public network is asked first, so a wrong address or no connection leaves the person where they are
    if (io { Net.isKohai(url) }.getOrNull() != true) { snack.showSnackbar(T["srv.notKohai"]); return }
    val r = io { Net.get("/api/kind", server = url) }
    (r.exceptionOrNull() as? WrongName)?.let { e ->
        if (e.sha256.isNotEmpty()) cert = UnknownCert(authority(Uri.parse(url)), e.sha256, e.names) else snack.showSnackbar(T["srv.certName", "h" to e.host, "n" to e.names.joinToString(", ").ifEmpty { "?" }]); return }
    if (r.exceptionOrNull() is UnknownCert) return   // the question is on the screen, and its answer comes back here
    if (r.getOrNull()?.json?.optString("kind") != "public") { snack.showSnackbar(T[if (r.isFailure) "srv.off" else "srv.notKohai"]); return }
    var state = ""
    if (link) {
        val s = io { Net.post("/api/account/link/start") }.getOrNull()
        state = s?.json?.optString("state").orEmpty()
        if (s?.ok != true || state.isEmpty()) { snack.showSnackbar(if (s == null) T["srv.off"] else linkErr(s)); return }
    }
    io { Twin.toPublic(url); if (state.isNotEmpty()) Twin.startTrip(state) }
    opened()
    if (Repo.signedIn) afterSignIn()
}

suspend fun AppState.goOrg() { if (io { Twin.toOrg() }.getOrNull() == true) opened() }

/** Right after signing in: the link that was on its way asks for its confirmation, as the site's page does. */
fun AppState.afterSignIn() { if (Repo.isPublic) linkAsk = Twin.trip != null else Twin.checkOwner() }

/** The person confirmed: the public side gives a token for the link, and the organization keeps it with the public name. */
suspend fun AppState.finishLink(): String? {
    val state = Twin.trip ?: return T["s.acc.linkOld"]
    val org = Twin.org?.optString("server") ?: return T["s.acc.linkOld"]
    val a = io { Net.post("/api/pub/link", JSONObject().put("org", org)) }.getOrNull() ?: return T["srv.off"]
    if (!a.ok || a.json == null) return linkErr(a)
    val name = a.json.optString("name")
    io { Twin.endTrip(); Twin.toOrg() }
    opened()
    val b = io { Net.post("/api/account/link", JSONObject().put("token", a.json.optString("token")).put("state", state).put("name", name)) }.getOrNull()
    if (b?.ok == true) { io { Repo.refresh(true) }; changed() }
    ui?.launch { snack.showSnackbar(if (b?.ok == true) T["s.pn.linked", "n" to isolated(name)] else if (b == null) T["srv.off"] else linkErr(b)) }
    return null
}

suspend fun AppState.unlink() {
    val pub = Repo.isPublic
    val r = io { Net.post(if (pub) "/api/pub/unlink" else "/api/account/unlink") }.getOrNull()
    if (r?.ok == true) { io { Repo.refresh(true); if (!pub) Twin.forget() }; changed() }
    snack.showSnackbar(if (r?.ok == true) T["s.pn.unlinked"] else if (r == null) T["srv.off"] else linkErr(r))
}

private fun linkErr(r: Res): String = T.words(r.json?.optJSONObject("error")?.optString("key") ?: r.err())
