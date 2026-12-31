package labs.vestacore.kohai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The data the server lets this person see (GET /api/state), kept on the phone for reading without signal.
 * What is kept: the last full state (posts, people, categories, onboarding), the pictures of posts that were
 * opened, and posts written without signal (the outbox), sent when the connection is back.
 */
object Repo {
    private lateinit var dir: File
    /* Every screen that reads the data redraws when it changes. The screens get the same AppState each time, so Compose
       skipped them, and a tap that changed the data (the language, email notifications) showed nothing until the app
       was opened again. Reading D now reads this counter, and every change moves it. */
    private val rev = androidx.compose.runtime.mutableIntStateOf(0)
    private var data: JSONObject = JSONObject()
    var D: JSONObject
        get() { rev.intValue; return data }
        private set(x) { data = x; touch() }
    /** Marks the data as changed (after a change made in place, before the server answers). */
    fun touch() { rev.intValue++ }

    /* Changes made on the screen that the server has not confirmed yet.
       A tap changed the person's own
       account object in place, but a read from the server or the next save put a fresh copy of the data in place, so
       the screen still held the old object (the next tap changed nothing that was shown) or showed the value from
       before the tap until the last answer came. Now a tap is kept here, laid over every copy of the data that comes
       in, and let go only when the save that carries that very value has an answer. */
    private val pendingMine = java.util.concurrent.ConcurrentHashMap<String, Any>()
    private val pendingParts = java.util.concurrent.ConcurrentHashMap<String, Any>()
    /* the values a tap put on the screen. A save of one of them sends the latest tap's value (a quicker tap may have
       come since); a value saved without being shown first is itself the newest change */
    private val shown = java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Any, Boolean>()))
    private fun latest(map: java.util.concurrent.ConcurrentHashMap<String, Any>, key: String, v: Any): Any {
        if (v in shown) map.putIfAbsent(key, v) else map[key] = v
        return map[key] ?: v
    }
    // laid over the fresh data BEFORE it is put in place, so a tap in between never reads the copy without its own change
    private fun overlay(d: JSONObject) { overlayMine(d); pendingParts.forEach { (k, v) -> d.put(k, v) } }
    private fun overlayMine(d: JSONObject) {
        if (pendingMine.isNotEmpty()) d.optJSONArray("users")?.let { a -> (0 until a.length()).map { a.optJSONObject(it) }.firstOrNull { it?.optString("id") == me } }
            ?.let { u -> pendingMine.forEach { (k, v) -> u.put(k, v) } }
    }
    /** A field of my own account, shown at once and kept on screen until its save is answered. */
    /** A field of my own account as last shown: a tap builds on this, not on the data a save may be replacing meanwhile. */
    fun mineNow(field: String): Any? = pendingMine[field] ?: meUser()?.opt(field)
    // a save of my own field that comes after a newer one was sent has nothing to send (the same order rule as saveKey)
    // each save lets go only of its own tap: a newer tap it carried has its own save on the way, which must still see it
    private fun staleMine(field: String, value0: Any): Boolean = synchronized(shownSeq) {
        val sq = shownSeq[value0]; if (sq != null && sq <= (sentSeq["mine:$field"] ?: 0L)) { shownSeq.remove(value0); shown.remove(value0); true } else false }
    private fun sentMine(field: String, value: Any) = synchronized(shownSeq) { shownSeq[value]?.let { sq -> sentSeq.merge("mine:$field", sq) { x, y -> maxOf(x, y) } } }
    fun showMine(field: String, value: Any) { shown.add(value); synchronized(shownSeq) { shownSeq[value] = ++seqNext }; pendingMine[field] = value; data.let { _ -> user(me)?.put(field, value) }; touch() }
    var v: Int = 0; private set
    var me: String = ""; private set
    var kind: String = "org"; private set
    var fromCache = false; private set

    private lateinit var root: File
    private fun folder(slot: String) = File(root, "kohai$slot").apply { mkdirs() }
    /* Goes up when the person moves to their other account. A change that was made in the first one and waited its turn is
       dropped, never sent to the other server. */
    @Volatile private var epoch = 0
    /* The account a piece of work started in (AppState.io). A tap may save two or three things one after another: when the
       person moves in the middle, the rest belongs to the first account and is dropped with it. */
    private val startedIn = ThreadLocal<Int?>()
    private fun mine0(): Int = startedIn.get() ?: epoch
    fun account(): Int = epoch
    fun <R> within(account: Int, block: () -> R): R { val was = startedIn.get(); startedIn.set(account); try { return block() } finally { startedIn.set(was) } }
    fun moved(): Boolean = mine0() != epoch

    /** The other account of the person takes this one's place (Twin.move): under both locks, so no save and no read is in
     *  the middle, and with the other folder's content. */
    fun swap(change: () -> Unit) = synchronized(saveLock) { synchronized(this) {
        change()
        epoch++; dir = folder(Prefs(KohaiApp.ctx).slot)
        pendingMine.clear(); pendingParts.clear(); shown.clear(); synchronized(shownSeq) { shownSeq.clear() }; sentSeq.clear(); rebuild = { it }; lastSave = 0L
        me = ""; kind = "org"; v = 0; fromCache = false; D = JSONObject()
        load()
    } }
    /** The folder of the account that is not open: emptied. */
    fun wipeOther() { Vault.deleteUnder(folder(if (Prefs(KohaiApp.ctx).slot.isEmpty()) "2" else "")) }

    fun init(ctx: Context) {
        root = ctx.filesDir; dir = folder(Prefs(ctx).slot)
        cacheDir = ctx.cacheDir
        plainCopies(ctx.cacheDir, olderThanMs = 24L * 3600 * 1000)
        if (!Vault.ok) File(dir, "img").deleteRecursively()  // no Keystore: pictures are fetched again, not kept
        load()
    }

    private fun load() {
        Vault.readText(File(dir, "state.json"))?.let {
            try {
                val j = JSONObject(it)
                D = j.getJSONObject("D"); v = j.optInt("v"); me = j.optString("me"); kind = j.optString("kind", "org")
                fromCache = true
            } catch (_: Exception) {}
        }
    }

    val signedIn get() = me.isNotEmpty()

    private fun keep() {
        Vault.writeText(File(dir, "state.json"), JSONObject().put("D", D).put("v", v).put("me", me).put("kind", kind).toString())
    }

    /** Who am I, and the whole state. Throws on no connection (the cached state stays). */
    /* Saving and reading from the server one at a time, and never back to an older version: a news check that left before
       a save and came back after it put the old language back. */
    @Synchronized
    fun refresh(force: Boolean = false): Res {
        if (me.isEmpty()) {
            val w = Net.get("/api/me")
            if (!w.ok) return w
            me = w.json?.optString("me") ?: ""; kind = w.json?.optString("kind", "org") ?: "org"
        }
        val r = Net.get("/api/state")
        // while a save is on its way, a read started elsewhere does not replace the data: it would bring back the value
        // from before the change, and a switch jumped back and forth. The save reads it after.
        if (!force && waiting.get() > 0) return r
        if (r.ok && r.json?.has("D") == true && (r.json.optInt("v") >= v || System.currentTimeMillis() - lastSave > 10_000)) {
            val nd = r.json.getJSONObject("D"); overlay(nd); D = nd; v = r.json.optInt("v")
            fromCache = false
            keep()
        }
        return r
    }

    fun setMe(id: String, k: String) { me = id; kind = k; keep() }

    fun signOut() {
        me = ""; D = JSONObject(); v = 0
        Vault.delete(File(dir, "state.json")); Vault.delete(File(dir, "outbox.json")); Vault.delete(File(dir, "refused.json"))
        Vault.deleteUnder(File(dir, "img")); forgetPics()
        plainCopies(cacheDir, olderThanMs = 0)
    }

    private var cacheDir: File? = null

    /** Files that other apps must read as they are (a file opened in the phone's viewer, a video for the player, a
     *  camera shot before upload) cannot be encrypted. They live in the cache folder and go away at sign-out, and
     *  after a day otherwise */
    private fun plainCopies(cache: File?, olderThanMs: Long) {
        cache ?: return
        val now = System.currentTimeMillis()
        (File(cache, "photos").listFiles().orEmpty().toList() + cache.listFiles().orEmpty().filter { it.name.startsWith("video-") })
            .filter { now - it.lastModified() >= olderThanMs }.forEach { it.delete() }
    }

    // ------------------------------------------------------------ reading the state

    fun list(key: String): List<JSONObject> = D.optJSONArray(key)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
    fun user(id: String?) = list("users").firstOrNull { it.optString("id") == id }
    fun meUser() = user(me)
    /** The primary admin (org.owner, or the first active system admin), as the site's r10Owner. */
    fun owner(): String? {
        val users = list("users").filter { !it.optBoolean("blocked") && !it.optBoolean("del") }.map { it.optString("id") }.toSet()
        val admins = list("assign").filter { it.optString("role") == "sys_admin" && it.optString("user") in users }.map { it.optString("user") }
        val o = D.optJSONObject("org")?.optString("owner").orEmpty()
        return if (o in admins) o else admins.firstOrNull()
    }
    fun isOwner(): Boolean = owner() == me
    val isPublic get() = kind == "public"
    /** A writer on a public network as they chose to be shown (the site's shownName): the full name, the first name
     *  with the first letter of the family name (the default), or no name. An organization shows the name as it is. */
    fun shownName(by: String, anon: Boolean = false): String {
        if (!isPublic) return T.who(by)
        if (anon || by.startsWith("~")) return T["pv.anonName"]
        val u = list("users").firstOrNull { it.optString("display") == by }
        // The server sends a member only what a person shows (server, app/pubnames.py): the person comes
        // under a key, "@" + the record id, with "shown" next to it ("" for no name). A post without a name is "~" + its id.
        if (u != null && u.has("shown")) return u.optString("shown").ifEmpty { T["pv.anonName"] }
        if (by.startsWith("@")) return T["pv.anonName"]
        val pv = u?.optJSONObject("priv")
        return when (pv?.optString("name").orEmpty().ifEmpty { "initial" }) {
            "full" -> T.who(by); "hidden" -> T["pv.anonName"]
            else -> by.trim().split(Regex("\\s+")).let { w -> if (w.size > 1) w[0] + " " + String(Character.toChars(w[1].codePointAt(0))) + "." else w[0] }
        }
    }
    /** A name as it may be written to the screen: a key of the public network becomes the shown name, anything else stays. */
    fun seen(name: String): String = if (isPublic && (name.startsWith("@") || name.startsWith("~"))) shownName(name) else name
    fun byOf(p: JSONObject) = shownName(p.optString("by"), p.optInt("anon") == 1 || p.optBoolean("anon"))
    /** The job title and the company next to a public post, each only if its writer shows it (the site's whoLine). */
    fun whoLine(p: JSONObject): String {
        if (p.optInt("anon") == 1 || p.optBoolean("anon")) return ""
        val u = list("users").firstOrNull { it.optString("display") == p.optString("by") }; val pv = u?.optJSONObject("priv")
        return listOf(p.optString("role").ifEmpty { u?.optString("role").orEmpty() }.takeIf { pv?.optInt("role", 1) != 0 },
            p.optString("company").ifEmpty { u?.optString("company").orEmpty() }.takeIf { pv?.optInt("company", 1) != 0 }).filter { !it.isNullOrEmpty() && it != "null" }.joinToString(", ")
    }
    fun post(id: String?) = list("extra").firstOrNull { it.optString("id") == id }
    /** A post in the trash stays in the data of whoever can bring it back; the lists do not show it. */
    fun trashed(id: String) = D.optJSONObject("trash")?.has(id) == true
    private val DATE = Regex("(\\d+)\\.(\\d+)\\.(\\d+)")
    /** A post's date as a number that sorts (its "d" is day.month.year), 0 when there is none: the site's pdate(). */
    fun pdate(p: JSONObject): Int = DATE.find(p.optString("d"))?.destructured?.let { (d, m, y) -> y.toInt() * 10000 + m.toInt() * 100 + d.toInt() } ?: 0
    /** Newest first, like the site's lists (they were in the order of the data here); posts of one day keep their order. */
    fun posts(): List<JSONObject> = list("extra").filter { !trashed(it.optString("id")) }.sortedByDescending { pdate(it) }
    fun wrote(p: JSONObject) = p.optString("byId") == me || p.optString("uid") == me ||
        (p.optString("byId").isEmpty() && p.optString("uid").isEmpty() && p.optString("by").isNotEmpty() && p.optString("by") == meUser()?.optString("display"))
    /** The server's rule (store.can_edit_post): the writer, or editing rights in one of the post's units (its own unit, and
     *  the chosen units of a "units" post), or anywhere for a post with no unit. */
    fun canEditPost(p: JSONObject): Boolean {
        if (wrote(p) || isAdmin() || can("edit_all", orgOnly = true)) return true
        val unit = p.optString("unit").takeIf { it.isNotEmpty() && it != "null" }
        if (unit == null) return can("edit_all")
        val chosen = if (p.optString("vis") == "units") p.optJSONArray("units")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty() else emptyList()
        return (listOf(unit) + chosen).filter { it.isNotEmpty() }.any { canIn("edit_all", it) }
    }
    fun cats(): List<JSONObject> = if (isPublic) fields() else list("cats")
    fun fields(): List<JSONObject> = D.optJSONObject("org")?.optJSONArray("fields")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList()
    fun catOf(p: JSONObject): String = if (isPublic) p.optString("field") else D.optJSONObject("pcat")?.optString(p.optString("id")) ?: ""
    fun marked(id: String) = D.optJSONObject("marks")?.optBoolean(id) == true
    fun answers(id: String) = D.optJSONObject("answers")?.optJSONArray(id)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
    fun stepPics(id: String, step: Int): List<String> = D.optJSONObject("stepimg")?.optJSONObject(id)?.optJSONArray(step.toString())
        ?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
    fun orgName(lang: String) = D.optJSONObject("org")?.optJSONObject("name")?.let { it.optString(lang).ifEmpty { it.optString("en") } } ?: ""
    fun units(): List<JSONObject> = list("units")

    fun name(o: JSONObject?, lang: String): String {
        val n = o?.optJSONObject("name") ?: o ?: return ""
        return n.optString(lang).ifEmpty { n.optString(if (lang == "he") "en" else "he") }
    }

    // ------------------------------------------------------------ onboarding (read, and the few things the person does)

    /** The path this person goes through, as the server works it out: by job, then by unit going up, then the organization's. */
    fun myPath(): List<JSONObject> = pathOf(me)

    /** The key of the path a person gets: "job:<id>", "unit:<id>", or "" for the organization's. */
    fun pathKey(uid: String): String {
        val u = user(uid) ?: return ""
        val paths = D.optJSONObject("paths")
        fun has(k: String) = (paths?.optJSONArray(k)?.length() ?: 0) > 0
        u.optString("job").takeIf { it.isNotEmpty() && has("job:$it") }?.let { return "job:$it" }
        val parent = units().associate { it.optString("id") to it.optString("parent") }
        val ui = u.optJSONArray("units")
        if (ui != null) for (i in 0 until ui.length()) {
            var x: String? = ui.optString(i); val seen = HashSet<String>()
            while (!x.isNullOrEmpty() && x != "null" && seen.add(x)) { if (has("unit:$x")) return "unit:$x"; x = parent[x] }
        }
        return ""
    }

    fun pathItems(key: String): List<JSONObject> = (if (key.isEmpty()) D.optJSONArray("path") else D.optJSONObject("paths")?.optJSONArray(key))
        ?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()

    fun pathOf(uid: String): List<JSONObject> = pathItems(pathKey(uid)) +
        (D.optJSONObject("pextra")?.optJSONArray(uid)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList())

    fun stateOf(uid: String, item: String): String = D.optJSONObject("onboard")?.optJSONObject(uid)?.optString(item) ?: ""
    fun pnote(uid: String, item: String): JSONObject = D.optJSONObject("pnotes")?.optJSONObject(uid)?.optJSONObject(item) ?: JSONObject()

    fun inOnboarding() = D.optJSONObject("onboard")?.has(me) == true || D.optJSONObject("mentor")?.has(me) == true
    fun status(item: String): String = D.optJSONObject("onboard")?.optJSONObject(me)?.optString(item) ?: ""
    /** The organization's stages, or the three the site uses when none were set (first day, week, month). */
    /** Day 1 is the first workday and 0 is before it (as on the site); the old default 0, 1, 7 reads as 1, 2, 8. */
    fun stages(): List<JSONObject> {
        val st = D.optJSONObject("org")?.optJSONArray("stages")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } }?.takeIf { it.isNotEmpty() }
            ?: return listOf(JSONObject().put("id", "day").put("day", 1), JSONObject().put("id", "week").put("day", 2), JSONObject().put("id", "month").put("day", 8))
        if (st.size == 3 && st.map { it.optString("id") } == listOf("day", "week", "month") && st.map { it.opt("day") } == listOf<Any?>(0, 1, 7))
            return st.mapIndexed { i, o -> JSONObject(o.toString()).put("day", listOf(1, 2, 8)[i]) }
        return st
    }
    fun hasQuiz(item: String) = D.optJSONObject("quiz")?.has(item) == true

    // ------------------------------------------------------------ changes: only the parts that changed, with the version

    /** An older version is taken only well after a save (a server restored from a backup starts lower). */
    private var lastSave = 0L

    /* Switches went off and on again with a delay. Two quick changes were sent side by side, and
       the answer to the first one brought back data without the second, so the screen jumped back until the second
       answer came. Saves now go one after another, the screen keeps a change at once (saveKey), and the data is
       read back from the server only after the last save in the queue. */
    private val saveLock = Any()
    private val waiting = java.util.concurrent.atomic.AtomicInteger()

    private fun save(parts: JSONObject, own: ((JSONObject) -> JSONObject)? = null): Res {
        val ep = mine0(); if (ep != epoch) return Res(409, null)
        // its own way to rebuild after a 409: the shared one could already be another quick save's
        val rb = own ?: rebuild
        // every change shows at once, before the answer;
        // a refusal brings the server's data back with the answer
        // and the taps shown meanwhile stay on top (a copy of the users made on another thread must not undo a tap of this frame)
        overlayMine(parts); parts.keys().forEach { key -> data.put(key, parts.get(key)) }; overlay(data); touch()
        waiting.incrementAndGet()
        try {
            synchronized(saveLock) {
                if (ep != epoch) return Res(409, null)
                lastSave = System.currentTimeMillis()
                var r = Net.post("/api/state", JSONObject().put("base", v).put("D", parts).put("partial", 1))
                if (r.code == 409) {
                    // someone else changed the data: read it, put this change back on top at once (the screen must not
                    // show the old value meanwhile, and send it again
                    refresh(true)
                    val again = rb(parts)
                    overlayMine(again); again.keys().forEach { key -> data.put(key, again.get(key)) }; overlay(data); touch()
                    r = Net.post("/api/state", JSONObject().put("base", v).put("D", again).put("partial", 1))
                }
                // the answer's changes (P) are applied even when more saves wait: the data then holds the server's
                // addresses for the pictures, and the next post does not send them again
                if (waiting.get() == 1) after(r) else if (r.ok && r.json?.has("P") == true) after(r) else r.json?.optInt("v", 0)?.takeIf { it > v }?.let { v = it }
                return r
            }
        } finally { waiting.decrementAndGet() }
    }

    /** After a 409 the parts are made again on top of the fresh data. */
    private var rebuild: (JSONObject) -> JSONObject = { it }

    // after a save the server sends only what changed (P), as the site applies it (server_block.js patch): applied here
    // instead of reading the whole data again, which made every post wait for a full download (slow posting)
    private fun after(r: Res) {
        val j = r.json
        if (r.ok && j != null && j.has("P") && !j.has("D")) { try { patch(j.getJSONObject("P"), j.optJSONArray("gone"), j.optInt("v", v)); return } catch (e: Exception) {} }
        if (j?.has("D") == true || j?.has("P") == true) refresh(true) else if (r.ok) refresh(true)
    }

    private fun patch(P: JSONObject, gone: JSONArray?, ver: Int) {
        val nd = JSONObject(data.toString())
        P.keys().forEach { k ->
            val x = P.get(k)
            if (x is JSONObject && x.has("\$ids")) {
                val map = HashMap<String, Any>()
                nd.optJSONArray(k)?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.let { r -> if (r.has("id")) map[r.get("id").toString()] = r } }
                x.optJSONObject("\$upd")?.let { u -> u.keys().forEach { id -> map[id] = u.get(id) } }
                val ids = x.getJSONArray("\$ids"); val out = JSONArray()
                for (i in 0 until ids.length()) map[ids.get(i).toString()]?.let { out.put(it) }
                nd.put(k, out)
            } else if (x is JSONObject && x.has("\$sub")) {
                val o = JSONObject((nd.optJSONObject(k) ?: JSONObject()).toString())
                val sub = x.getJSONObject("\$sub"); sub.keys().forEach { z -> o.put(z, sub.get(z)) }
                x.optJSONArray("\$del")?.let { d -> for (i in 0 until d.length()) o.remove(d.optString(i)) }
                nd.put(k, o)
            } else nd.put(k, x)
        }
        if (gone != null) for (i in 0 until gone.length()) nd.remove(gone.optString(i))
        overlay(nd); D = nd; if (ver > v) v = ver
        keep()
    }

    fun toggleMark(id: String): Res {
        val make = { _: JSONObject -> JSONObject().put("marks", JSONObject((D.optJSONObject("marks") ?: JSONObject()).toString()).put(id, !marked(id))) }
        rebuild = make
        return save(make(JSONObject()))
    }

    fun setStatus(item: String, st: String): Res {
        val make = { _: JSONObject ->
            val ob = JSONObject((D.optJSONObject("onboard") ?: JSONObject()).toString())
            val mine = ob.optJSONObject(me) ?: JSONObject()
            if (st.isEmpty()) mine.remove(item) else mine.put(item, st)
            JSONObject().put("onboard", ob.put(me, mine))
        }
        rebuild = make
        return save(make(JSONObject()))
    }

    /** The look, light or dark, and the language, kept in the account like on the site (theme, mode, lang). */
    fun setMine(field: String, value0: String): Res = mine0().let { ep -> synchronized(saveLock) { if (ep != epoch) Res(409, null) else setMineLocked(field, value0) } }
    private fun setMineLocked(field: String, value0: String): Res {
        if (staleMine(field, value0)) return Res(200, JSONObject().put("ok", true))
        // the last value tapped wins, whatever order the saves of quick taps reach this point in
        val value = (latest(pendingMine, field, value0) as? String) ?: value0
        sentMine(field, value)
        val make = { _: JSONObject ->
            val all = JSONArray((D.optJSONArray("users") ?: JSONArray()).toString())
            for (i in 0 until all.length()) all.optJSONObject(i)?.takeIf { it.optString("id") == me }?.put(field, value)
            JSONObject().put("users", all)
        }
        rebuild = make
        // shown at once, before the server answers
        meUser()?.put(field, value); touch()
        try { return save(make(JSONObject()), make) } finally { pendingMine.remove(field, value); shown.remove(value0); synchronized(shownSeq) { shownSeq.remove(value0) } }
    }

    /**
     * Changes several keys at once on copies of them (onboard and pnotes together, for example), and sends only those.
     * After a conflict the change is made again on the fresh data, so nobody's change is lost.
     */
    fun edit(keys: List<String>, change: (JSONObject) -> Unit): Res {
        val make = { _: JSONObject ->
            JSONObject().also { p ->
                keys.forEach { k -> p.put(k, when (val x = D.opt(k)) { is JSONArray -> JSONArray(x.toString()); is JSONObject -> JSONObject(x.toString())
                    else -> if (k == "path") JSONArray() else JSONObject() }) }
                change(p)
            }
        }
        rebuild = make
        return save(make(JSONObject()))
    }

    /** My roles' permissions anywhere (read, post, edit_all, curate, manage_users, admin), or only at the organization level. */
    fun can(perm: String, orgOnly: Boolean = false): Boolean = list("assign").filter { it.optString("user") == me && (!orgOnly || it.optString("scope") == "org") }
        .any { a -> list("roles").firstOrNull { it.optString("id") == a.optString("role") }?.optJSONArray("perms")?.let { p -> (0 until p.length()).any { p.optString(it) == perm } } == true }

    /** A permission in this unit: given here, in a unit above it, or for the whole organization. */
    fun canIn(perm: String, unit: String): Boolean {
        val parent = units().associate { it.optString("id") to it.optString("parent") }
        val up = HashSet<String>(); var x: String? = unit
        while (!x.isNullOrEmpty() && x != "null" && up.add(x)) x = parent[x]
        return list("assign").filter { it.optString("user") == me && (it.optString("scope") == "org" || it.optString("scope") in up) }
            .any { a -> list("roles").firstOrNull { it.optString("id") == a.optString("role") }?.optJSONArray("perms")?.let { p -> (0 until p.length()).any { p.optString(it) == perm } } == true }
    }

    /** People whose account I manage: everyone, or those in the units where I am a manager. The site's canSeeUser. */
    fun seesUser(u: JSONObject): Boolean = isAdmin() || can("manage_users", orgOnly = true)
        || u.optJSONArray("units")?.let { a -> (0 until a.length()).any { canIn("manage_users", a.optString(it)) } } == true

    /** Whose account I may change: not someone who manages the whole organization, unless I do too. The site's canEditUser. */
    fun editsUser(u: JSONObject): Boolean = seesUser(u) && (isAdmin() || can("manage_users", orgOnly = true)
        || list("assign").none { a -> a.optString("user") == u.optString("id") && a.optString("scope") == "org"
            && list("roles").firstOrNull { it.optString("id") == a.optString("role") }?.optJSONArray("perms")?.let { p -> (0 until p.length()).any { p.optString(it) == "manage_users" || p.optString(it) == "admin" } } == true })

    /** Whose activity the server gives me: mine, of people I manage and of people I mentor. The site's actCan. */
    fun seesActivity(u: JSONObject): Boolean = u.optString("id").let { it == me || D.optJSONObject("mentor")?.optString(it) == me } || seesUser(u)

    /** A whole collection back to the server with changes made on a copy (users, units, org...). */
    /** Several keys in one save (a category deleted with its posts moved: cats and pcat). */
    fun saveParts(parts: JSONObject): Res {
        rebuild = { JSONObject(parts.toString()) }
        return save(parts)
    }

    /** Shows a change on the screen at once, on the main thread, before it is sent (saveKey sends it). */
    // the order the changes of one part were shown in: a save that arrives after a newer one was already sent has nothing
    // left to send
    // 
    private val shownSeq = java.util.Collections.synchronizedMap(java.util.IdentityHashMap<Any, Long>())
    private val sentSeq = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private var seqNext = 0L
    /** A change to one part, made on top of the last change shown for it (not on the data, which a read from the server can
     *  replace between two quick taps), shown at once; the copy to send is returned. */
    fun changeKey(key: String, change: (JSONObject) -> Unit): JSONObject = synchronized(shownSeq) {
        val o = JSONObject(((pendingParts[key] as? JSONObject) ?: D.optJSONObject(key) ?: JSONObject()).toString()); change(o); showNow(key, o); o }
    fun showNow(key: String, value: Any) { shown.add(value); synchronized(shownSeq) { shownSeq[value] = ++seqNext }; pendingParts[key] = value; data.put(key, value); touch() }

    // the pick and the send are one step under the save lock: a save that picked an older change cannot go out after a
    // newer one (seen in a test: the middle choice picked first, sent second, and the server kept it)
    fun saveKey(key: String, value0: Any): Res = mine0().let { ep -> synchronized(saveLock) { if (ep != epoch) Res(409, null) else saveKeyLocked(key, value0) } }
    private fun saveKeyLocked(key: String, value0: Any): Res {
        val value: Any
        synchronized(shownSeq) {
            val mine = shownSeq[value0]
            if (mine != null && mine <= (sentSeq[key] ?: 0L)) { shownSeq.remove(value0); shown.remove(value0); return Res(200, JSONObject().put("ok", true)) }
            value = latest(pendingParts, key, value0)   // the last change shown wins, whatever order quick saves arrive in
            shownSeq[value]?.let { sq -> sentSeq.merge(key, sq) { x, y -> maxOf(x, y) } }
        }
        rebuild = { JSONObject().put(key, value) }
        D.put(key, value); touch()
        try { return save(JSONObject().put(key, value)) { JSONObject().put(key, value) } } finally { pendingParts.remove(key, value); shown.remove(value0); shownSeq.remove(value0) }
    }

    /** Copies of what the state holds, to change and send back. */
    fun copyArr(key: String) = JSONArray((D.optJSONArray(key) ?: JSONArray()).toString())
    fun copyObj(key: String) = JSONObject((D.optJSONObject(key) ?: JSONObject()).toString())

    fun isAdmin(): Boolean = list("assign").any { it.optString("user") == me && it.optString("role") == "sys_admin" }
    fun unitName(id: String?, lang: String) = list("units").firstOrNull { it.optString("id") == id }?.let { name(it, lang) } ?: ""

    /** A number field of my own account (mfa: the code by email, when the organization leaves it to each person). */
    fun setMineInt(field: String, value0: Int): Res = mine0().let { ep -> synchronized(saveLock) { if (ep != epoch) Res(409, null) else setMineIntLocked(field, value0) } }
    private fun setMineIntLocked(field: String, value0: Int): Res {
        if (staleMine(field, value0)) return Res(200, JSONObject().put("ok", true))
        // the last value tapped wins, whatever order the saves of quick taps reach this point in
        val value = (latest(pendingMine, field, value0) as? Int) ?: value0
        sentMine(field, value)
        val make = { _: JSONObject ->
            val all = JSONArray((D.optJSONArray("users") ?: JSONArray()).toString())
            for (i in 0 until all.length()) all.optJSONObject(i)?.takeIf { it.optString("id") == me }?.put(field, value)
            JSONObject().put("users", all)
        }
        rebuild = make
        meUser()?.put(field, value); touch()
        try { return save(make(JSONObject()), make) } finally { pendingMine.remove(field, value); shown.remove(value0); synchronized(shownSeq) { shownSeq.remove(value0) } }
    }

    /** An object field of my own account (notif). */
    fun setMineObj(field: String, value0: JSONObject): Res = mine0().let { ep -> synchronized(saveLock) { if (ep != epoch) Res(409, null) else setMineObjLocked(field, value0) } }
    private fun setMineObjLocked(field: String, value0: JSONObject): Res {
        if (staleMine(field, value0)) return Res(200, JSONObject().put("ok", true))
        // the last value tapped wins, whatever order the saves of quick taps reach this point in
        val value = (latest(pendingMine, field, value0) as? JSONObject) ?: value0
        sentMine(field, value)
        val make = { _: JSONObject ->
            val all = JSONArray((D.optJSONArray("users") ?: JSONArray()).toString())
            for (i in 0 until all.length()) all.optJSONObject(i)?.takeIf { it.optString("id") == me }?.put(field, JSONObject(value.toString()))
            JSONObject().put("users", all)
        }
        rebuild = make
        meUser()?.put(field, value); touch()
        try { return save(make(JSONObject()), make) } finally { pendingMine.remove(field, value); shown.remove(value0); synchronized(shownSeq) { shownSeq.remove(value0) } }
    }

    /** Someone with a role beyond member somewhere: the site's admin pages are offered in the menu. */
    fun manages(): Boolean = list("assign").any { it.optString("user") == me && it.optString("role") != "member" }

    /** "Post without a name by default", in the profile of a public network. */
    fun anonByDefault(): Boolean = (mineNow("priv") as? JSONObject)?.let { it.optInt("anon") == 1 || it.optBoolean("anon") } == true

    fun answer(pid: String, text: String, lang: String): Res {
        val u = meUser() ?: return Res(401, null)
        val a = JSONObject().put("id", newId("a")).put("by", u.optString("display")).put("company", u.optString("company"))
            .put("role", u.optString("role")).put("lang", lang).put("d", today()).put("votes", 0).put("text", text).put("anon", if (isPublic && anonByDefault()) 1 else 0)   // the default of the profile, as the site
        val make = { _: JSONObject ->
            val all = JSONObject((D.optJSONObject("answers") ?: JSONObject()).toString())
            val l = all.optJSONArray(pid) ?: JSONArray()
            all.put(pid, l.put(a)); JSONObject().put("answers", all)
        }
        rebuild = make
        return save(make(JSONObject()))
    }

    // ------------------------------------------------------------ writing a post (or keeping it for later)

    data class Draft(val type: String, val title: String, val body: String, val cat: String, val vis: String, val photo: String?,
                     val tags: List<String> = emptyList(), val fixed: Boolean = false, val fix: String = "", val photos: List<String> = emptyList(),
                     val units: List<String> = emptyList(), val fileName: String = "", val fileData: String = "",
                     val guide: GParsed? = null, val anon: Boolean = false)

    fun build(d: Draft): JSONObject {
        val u = meUser() ?: JSONObject()
        val he = Regex("[֐-׿]").containsMatchIn(d.title)
        val units = u.optJSONArray("units")
        val p = JSONObject().put("id", newId("n")).put("public", isPublic).put("anon", if (isPublic && d.anon) 1 else 0)
            .put("field", if (isPublic) d.cat else u.optString("field", "it").ifEmpty { "it" })
            .put("company", u.optString("company")).put("role", u.optString("role"))
            .put("type", d.type).put("lang", if (he) "he" else "en").put("title", d.title).put("tags", JSONArray(d.tags))
            .put("unit", if (isPublic || units == null || units.length() == 0) "" else units.optString(0))
            .put("region", u.optString("region")).put("by", u.optString("display")).put("d", today())
            .put("votes", 0).put("saved", 0).put("vis", if (isPublic) "public" else d.vis)
        when (d.type) {
            "guide" -> if (d.guide != null) {
                // written with the keywords: steps with their boxes, when to use and what you need (as on the site)
                p.put("steps", Guide.stepsJson(d.guide.steps))
                if (d.guide.whenText.isNotEmpty()) p.put("when", d.guide.whenText)
                if (d.guide.need.isNotEmpty()) p.put("need", JSONArray(d.guide.need))
            } else {
                val steps = JSONArray()
                d.body.lines().map { it.trim().replace(Regex("^(\\d+[.)]|שלב\\s*\\d+[:.]?|Step\\s*\\d+[:.]?)\\s*", RegexOption.IGNORE_CASE), "") }
                    .filter { it.isNotEmpty() }.forEach { steps.put(JSONArray(listOf("task_alt", it, "", "", "", "", ""))) }
                p.put("steps", steps)
            }
            "question" -> p.put("body", d.body).put("answers", 0)
            "issue" -> { p.put("body", d.body).put("fixed", d.fixed); if (d.fixed && d.fix.isNotBlank()) p.put("fix", d.fix.trim()) }
            // a "file" post as the site keeps it: the name with the size, and the file itself
            "file" -> { p.put("body", d.body); if (d.fileName.isNotEmpty()) p.put("file", d.fileName).put("fileData", d.fileData) }
            else -> p.put("body", d.body)
        }
        if (!isPublic && d.vis == "units") p.put("units", JSONArray(d.units))
        (listOfNotNull(d.photo) + d.photos).takeIf { it.isNotEmpty() }?.let { p.put("pics", JSONArray(it)) }
        return p
    }

    fun publish(p: JSONObject, cat: String, simg: JSONObject? = null): Res {
        val make = { _: JSONObject ->
            val extra = JSONArray().put(p)
            list("extra").forEach { extra.put(it) }
            val parts = JSONObject().put("extra", extra)
            if (!isPublic && cat.isNotEmpty()) parts.put("pcat", JSONObject((D.optJSONObject("pcat") ?: JSONObject()).toString()).put(p.optString("id"), cat))
            // the photos of each step of a new guide, read again on every try so a 409 keeps other people's photos
            if (simg != null && simg.length() > 0) parts.put("stepimg", JSONObject((D.optJSONObject("stepimg") ?: JSONObject()).toString()).put(p.optString("id"), simg))
            parts
        }
        rebuild = make
        return save(make(JSONObject()))
    }

    private fun outbox(): JSONArray = Vault.readText(File(dir, "outbox.json"))?.let { try { JSONArray(it) } catch (e: Exception) { null } } ?: JSONArray()
    fun pending(): Int = outbox().length()
    fun queue(p: JSONObject, cat: String, simg: JSONObject? = null) { Vault.writeText(File(dir, "outbox.json"), outbox().put(JSONObject().put("p", p).put("cat", cat).apply { if (simg != null) put("simg", simg) }).toString()) }

    /** Sends what was written without signal. Returns how many went out. */
    // one with the saves: moving to the other account waits for it, so what was written for one server never goes to the other
    fun flush(): Int = synchronized(saveLock) { flushLocked() }
    private fun flushLocked(): Int {
        val box = outbox(); if (box.length() == 0) return 0
        val left = JSONArray(); var sent = 0
        for (i in 0 until box.length()) {
            val x = box.getJSONObject(i)
            val r = try { publish(x.getJSONObject("p"), x.optString("cat"), x.optJSONObject("simg")) } catch (e: Exception) { left.put(x); continue }
            if (r.ok) sent++ else if (r.code == 401 || r.code >= 500 || r.code == 429) left.put(x)
            // the server read it and said no: kept aside with the reason, so the writer can fix it or let it go
            else refuse(x.put("why", JSONArray(denied(r))))
        }
        Vault.writeText(File(dir, "outbox.json"), left.toString())
        return sent
    }

    /** What the server refused, as the list of reasons it gave. */
    fun denied(r: Res): List<String> = r.json?.optJSONArray("errors")?.let { a -> (0 until a.length()).map { a.optString(it) } }?.takeIf { it.isNotEmpty() } ?: listOf(r.err())

    /** Posts written without signal that the server refused later. Each: p (the post), cat, why. */
    fun refused(): List<JSONObject> = Vault.readText(File(dir, "refused.json"))?.let { t -> try { JSONArray(t) } catch (e: Exception) { null } }
        ?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
    private fun refuse(x: JSONObject) { Vault.writeText(File(dir, "refused.json"), JSONArray(refused().takeLast(9) + x).toString()) }
    fun dropRefused(id: String) { Vault.writeText(File(dir, "refused.json"), JSONArray(refused().filter { it.optJSONObject("p")?.optString("id") != id }).toString()) }
    /** A refused post, opened again in the writing screen (read once by it). */
    var seed: JSONObject? = null
    /** A person's picture by the name on a post, as the site's photoOf: on a public network only when they show it. */
    private var photoAt = -1
    private var photos: Map<String, String> = emptyMap()
    fun photoOf(name: String): String? {
        if (photoAt != rev.intValue) {
            photos = list("users").mapNotNull { u ->
                val ph = u.optString("photo"); val pv = u.optJSONObject("priv")
                if (ph.isEmpty() || ph == "null" || ph == "0") null
                else if (isPublic && u.optString("id") != me && !(pv?.optInt("photo") == 1 || pv?.optBoolean("photo") == true)) null
                else u.optString("display") to ph }.toMap()
            photoAt = rev.intValue
        }
        return photos[name]
    }

    /** A post to make a sticker for: the stickers page opens with it already chosen (from the post page). */
    var stickerSeed: String? = null
    /** A practice whose "Assign" part should open when its page opens (pressed on its card in the list; read once). */
    var assignSeed: String? = null

    // ------------------------------------------------------------ pictures, kept for reading without signal

    // a few pictures at a time, not every picture of the list at once
    private val picGate = java.util.concurrent.Semaphore(3)
    // the last answer for a picture that did not come: only 409 (still being processed on the server) is worth asking again
    private val picCode = java.util.concurrent.ConcurrentHashMap<String, Int>()
    fun pictureProcessing(url: String) = picCode[url] == 409
    fun picture(url: String): ByteArray? {
        if (url.startsWith("data:")) return android.util.Base64.decode(url.substringAfter(","), android.util.Base64.DEFAULT)
        if (!url.startsWith("/api/media/")) return null
        val f = File(File(dir, "img").apply { mkdirs() }, sha(url))
        Vault.read(f)?.let { return it }
        // the first request of a picture often failed without reaching the server (a kept connection the server had
        // already closed 2 requests for 4 pictures, which came only after a minute): asked
        // again at once, a few times, before giving up
        var r: Res? = null
        for (i in 0 until 4) {
            r = try { picGate.acquire(); try { Net.bytes(url) } finally { picGate.release() } } catch (e: Exception) { null }
            if (r != null && (r.ok || r.code == 404 || r.code == 401 || r.code == 403)) break
            Thread.sleep(250L * (i + 1))
        }
        if (r == null || !r.ok || r.bytes == null || r.bytes.isEmpty()) { picCode[url] = r?.code ?: 0; return null }
        picCode.remove(url)
        if (Vault.ok) Vault.write(f, r.bytes)  // without the Keystore pictures are not kept at all, not even in memory
        trimPictures()
        return r.bytes
    }

    private fun trimPictures(max: Long = 60L * 1024 * 1024) {
        val files = File(dir, "img").listFiles()?.sortedByDescending { it.lastModified() } ?: return
        var total = 0L
        files.forEach { total += it.length(); if (total > max) it.delete() }
    }

    private fun sha(s: String) = MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    fun newId(prefix: String) = prefix + java.lang.Long.toString(System.currentTimeMillis(), 36) + (1..4).map { "abcdefghijklmnopqrstuvwxyz0123456789".random() }.joinToString("")
    fun today(): String = SimpleDateFormat("d.M.yyyy", Locale.US).format(Date())
    /** A stored date as it is shown: with "/" (2/12/2026), as on the site. What is stored stays as it is. */
    fun dshow(s: String): String = Regex("\\b(\\d{1,2})\\.(\\d{1,2})\\.(\\d{2,4})\\b").replace(s, "$1/$2/$3")
}
