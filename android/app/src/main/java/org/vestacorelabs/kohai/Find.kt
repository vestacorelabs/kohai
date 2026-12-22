package org.vestacorelabs.kohai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton

/*
 * The global search: a magnifier right next to the bell opens a card in the bell's style with
 * one field that finds everything the person can open: posts, pages, settings and people. The site has the same
 * (client/search_block.js), with the same words (SiteText "s.gs.*") and the same lists of settings.
 * - Posts: /api/sem/search, the same search as the home page (words, and meaning when the server has the model), and
 *   the titles on the phone at once while it answers or when there is no connection.
 * - Pages and settings: the menu as it is drawn for this person, their own settings, and the organization settings for
 *   an admin. /api/sem/places finds them by meaning too. A card in the app's own pages is brought into view and marked
 *   (PanelTitle reads Find.target); a section that lives in the site window opens there, which marks it itself.
 * - People: for whoever sees the People page.
 */
object Find {
    /** The title of the card a page should bring into view once it is drawn (PanelTitle), then cleared. */
    var target by mutableStateOf<String?>(null)
    /** What was searched last: the card opens with it again after a result or another page,
     *  until the X clears it. */
    var lastQ = ""
    private val posts = HashMap<String, List<String>>()
    private val places = HashMap<String, List<String>>()

    class Place(val id: String, val icon: ImageVector, val title: String, val sub: String, val words: String, val group: String, val go: () -> Unit)

    private fun ids(a: JSONArray?): List<String> = a?.let { x -> (0 until x.length()).mapNotNull { x.optJSONArray(it)?.optString(0) } } ?: emptyList()

    suspend fun posts(q: String): List<String>? = posts[q] ?: withContext(Dispatchers.IO) {
        try { Net.get("/api/sem/search?q=" + java.net.URLEncoder.encode(q, "UTF-8")).json?.optJSONArray("res")?.let { ids(it) } } catch (e: Exception) { null }
    }?.also { posts[q] = it }

    suspend fun places(q: String, list: List<Place>): List<String>? = places[q] ?: withContext(Dispatchers.IO) {
        val a = JSONArray(); list.forEach { a.put(JSONArray().put(it.id).put(it.words)) }
        try { Net.post("/api/sem/places", JSONObject().put("q", q).put("places", a)).json?.optJSONArray("res")?.let { ids(it) } } catch (e: Exception) { null }
    }?.also { places[q] = it }

    fun forget() { posts.clear(); places.clear() }

    /** Lower case, no niqqud, final letters as the others: the same as the site's gsNorm. */
    fun norm(s: String) = s.replace(Regex("[֑-ׇ]"), "").lowercase()
        .map { when (it) { 'ך' -> 'כ'; 'ם' -> 'מ'; 'ן' -> 'נ'; 'ף' -> 'פ'; 'ץ' -> 'צ'; else -> it } }.joinToString("").replace(Regex("\\s+"), " ").trim()

    /** Every word of the search at the start of a word (in Hebrew after up to two prefix letters), as the site's gsHas. */
    fun has(text: String, nq: String): Boolean {
        val t = norm(text)
        return nq.split(' ').filter { it.isNotEmpty() }.all { w ->
            val e = Regex.escape(w)
            Regex(if (w[0] in 'א'..'ת') "(?:^|[^א-ת])[ובהלמשכ]{0,2}$e" else "(?:^|[^a-z0-9])$e").containsMatchIn(t)
        }
    }

    /** A post for the list under a search: the words as typed in one piece in its title, when or tags, or every word of
     *  the search anywhere in it, in any order. The same as the site's postHit and the server's semlex.has_all. */
    fun postHit(p: JSONObject, q: String): Boolean {
        val nq = norm(q)
        if (nq.isEmpty()) return true
        fun arr(key: String) = p.optJSONArray(key)?.let { a -> (0 until a.length()).joinToString(" ") { a.optString(it) } } ?: ""
        val head = listOf(p.optString("title"), p.optString("when"), arr("tags"), p.optString("company")).joinToString(" ")
        if (norm(head).contains(nq)) return true
        val steps = p.optJSONArray("steps")?.let { a -> (0 until a.length()).joinToString(" ") { i ->
            a.optJSONArray(i)?.let { x -> (1 until x.length()).mapNotNull { x.opt(it) as? String }.joinToString(" ") } ?: "" } } ?: ""
        return has(listOf(head, arr("need"), steps, p.optString("body"), p.optString("fix"), p.optString("file")).joinToString(" "), nq)
    }

    /** A place's words in both languages, so a Hebrew word finds an English screen too. */
    private fun both(vararg keys: String) = keys.joinToString("\n") { k -> listOf(T.inLang(k, "he"), T.inLang(k, "en")).filter { it.isNotBlank() }.joinToString(" / ") }
        .replace(Regex("<[^>]+>"), "")

    /** The organization settings that the app draws itself, by the title of their card. */
    private val NATIVE_CARDS = listOf("set.org", "s.cat.title", "set.signin", "set.addr", "s.ax.set")
    /** My settings, by the title of their card, in the page's order. */
    private val MINE_CARDS = listOf("notes", "mine.pw", "mfa.card", "s.pv.orgT", "me.theme", "s.ax.title", "s.gd.title", "con.t")
    /** My profile (the "me" tab of an organization), by the title of its cards. */
    private val PROFILE_CARDS = listOf("s.pf.details", "pf.perms", "s.me.mine")
    /** The organization settings that open in the site window: the site's own keys, with the explanation the site shows. */
    private val HELP = mapOf("set.s.posts" to "lead.posts", "side.path" to "lead.path", "r10.secT" to "lead.drill", "set.s.media" to "lead.media",
        "pk.t" to "pk.h", "sx.secT" to "lead.sec", "sx.privT" to "lead.priv", "r9.mailSet" to "r9.mailSetH", "lic.title" to "lead.lic", "set.s.backup" to "lead.backup")

    /** Everything this person can open, as the menu and the pages show it to them now. */
    fun index(st: AppState, tabs: List<Pair<String, ImageVector>>, page: (String) -> Unit, tab: (String) -> Unit): List<Place> {
        val out = ArrayList<Place>()
        fun add(id: String, icon: ImageVector, title: String, sub: String, words: String, group: String, go: () -> Unit) {
            if (title.isNotBlank() && out.none { it.id == id }) out.add(Place(id, icon, title, sub, (title + "\n" + words).take(300), group, go))
        }
        tabs.forEach { (key, icon) -> val k = if (key == "onb") "nav.onb" else key; add("tab:$key", icon, T[k], "", both(k), "pages") { tab(key) } }
        fun pg(name: String, icon: ImageVector, key: String) = add("page:$name", icon, T[key], "", both(key), "pages") { page(name) }
        if (!Repo.isPublic) pg("learn", Icons.Outlined.Quiz, "side.learn")
        if (!Repo.isPublic && Repo.manages()) {
            pg("overview", Icons.Outlined.SpaceDashboard, "side.overview"); pg("people", Icons.Outlined.Group, "side.people"); pg("units", Icons.Outlined.AccountTree, "side.units")
            if (Repo.isAdmin()) { pg("mails", Icons.Outlined.Mail, "side.mails"); pg("log", Icons.Outlined.History, "side.log") }
            if (canPacks()) pg("packs", Icons.Outlined.Inventory2, "s.pk.t")
            if (Repo.isAdmin()) pg("settings", Icons.Outlined.Settings, "side.settings")
            pg("qr", Icons.Outlined.QrCode2, "side.qr")
        }
        if (Repo.isPublic && Repo.isAdmin()) { pg("people", Icons.Outlined.Group, "side.people"); pg("log", Icons.Outlined.History, "side.log"); pg("settings", Icons.Outlined.Settings, "side.settings") }
        pg("mine", Icons.Outlined.Tune, "side.mine"); pg("about", Icons.Outlined.Info, "side.about")
        if (!st.locked) add("new", Icons.Outlined.Edit, T["new"], "", both("new"), "pages") { st.go(Screen.New) }
        // my settings: the cards of the page, brought into view there
        MINE_CARDS.forEach { key -> add("mine:$key", Icons.Outlined.Tune, T[key], T["side.mine"], both(key), "set") { target = T[key]; page("mine") } }
        if (!Repo.isPublic) PROFILE_CARDS.forEach { key -> add("me:$key", Icons.Outlined.Person, T[key], T["me"], both(key), "set") { target = T[key]; tab("me") } }
        // the organization settings, for an admin of an organization (a public network's settings are another page)
        if (Repo.isAdmin() && !Repo.isPublic) {
            NATIVE_CARDS.forEach { key -> add("org:$key", Icons.Outlined.Settings, T[key], T["side.settings"], both(key), "set") { target = T[key]; page("settings") } }
            SITE_SECTIONS.filter { it !in NATIVE_SECTIONS && (it != "sr.t" || Repo.isOwner()) }.forEach { key ->
                val help = HELP[key]?.let { T["s.$it"] }?.takeIf { !it.startsWith("s.") } ?: ""
                add("site:$key", Icons.Outlined.Settings, T["s.$key"], listOf(help, T["side.settings"]).filter { it.isNotEmpty() }.joinToString(" · "),
                    if (HELP[key] != null) both("s.$key", "s.${HELP[key]}") else both("s.$key"), "set") {
                    if (key == "pk.t") st.go(Screen.Page("packs", "")) else st.go(Screen.Page("site", key)) }
            }
        }
        return out
    }

    /** Whoever opens the People page finds everyone; anyone else finds the system people (admins, editors, unit
     *  managers) and whoever turned on "people can find me" (off on a public network until turned on), as the site
     *  (public_block.js). */
    /** The person's own page opens for those who manage them; for the rest, the card with the shared details. */
    fun opens(u: JSONObject) = if (Repo.isPublic) Repo.isAdmin() else Repo.editsUser(u)
    fun seesAll() = if (Repo.isPublic) Repo.isAdmin() else Repo.manages()
    fun staff(u: JSONObject): String {
        val roles = Repo.list("assign").filter { it.optString("user") == u.optString("id") }.map { it.optString("role") }
        return listOf("sys_admin", "editor", "unit_admin").firstOrNull { it in roles }.orEmpty()
    }
    fun findable(u: JSONObject): Boolean {
        val p = u.optJSONObject("priv")
        return if (p != null && p.has("find")) p.optInt("find", if (p.optBoolean("find")) 1 else 0) == 1 || p.optBoolean("find")
        else !Repo.isPublic
    }
    fun shown(u: JSONObject): String = if (u.has("shown")) u.optString("shown") else u.optString("display")
    fun people(): List<JSONObject> {
        if (seesAll()) return Repo.list("users").filter { !it.optBoolean("del") }
        return Repo.list("users").filter { !it.optBoolean("del") && !it.optBoolean("blocked") &&
            !(it.has("shown") && it.optString("shown").isEmpty()) && (staff(it).isNotEmpty() || findable(it)) }
    }
    fun sub(u: JSONObject): String = if (seesAll()) u.optString("username") else staff(u).let { r -> if (r.isNotEmpty()) T["s.r38.role.$r"] else u.optString("role") }
}

/** The card under the magnifier: the field, and what it finds, grouped as on the site. */
@Composable
fun FindCard(st: AppState, tabs: List<Pair<String, ImageVector>>, page: (String) -> Unit, tab: (String) -> Unit, close: () -> Unit) {
    val k = LocalLook.current
    var q by remember { mutableStateOf(Find.lastQ) }
    val focus = remember { FocusRequester() }
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val index = remember(st.version, T.lang) { Find.index(st, tabs, page, tab) }
    var srvPosts by remember { mutableStateOf<List<String>?>(null) }
    var srvPlaces by remember { mutableStateOf<List<String>>(emptyList()) }
    var who by remember { mutableStateOf<JSONObject?>(null) }  // a person found, for whoever cannot open the People page
    var asked by remember { mutableStateOf("") }  // the search the server has answered (or could not), for "nothing found"
    LaunchedEffect(Unit) { Find.forget(); delay(60); try { focus.requestFocus() } catch (_: Exception) {} }  // fresh answers each time it opens
    val qt = q.trim()
    LaunchedEffect(qt) {
        srvPosts = null; srvPlaces = emptyList()
        if (qt.length < 2) return@LaunchedEffect
        delay(300)
        srvPlaces = Find.places(qt, index) ?: emptyList()
        srvPosts = Find.posts(qt)
        asked = qt
    }
    // a search that found no post is kept for the editors, as the home field did before:
    // after 2.5 seconds without typing, not on a public network; the server checks it and keeps it
    LaunchedEffect(qt, srvPosts) {
        if (qt.length < 3 || Repo.isPublic || srvPosts?.isEmpty() != true) return@LaunchedEffect
        delay(2500)
        val have = Repo.D.optJSONArray("misses")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
        if (qt !in have) st.io { Net.post("/api/miss", JSONObject().put("q", qt)) }
    }
    val nq = Find.norm(qt)
    // posts: the server's order; while it answers or with no connection, the posts that have the words
    val posts = if (qt.length < 2) emptyList() else ((srvPosts ?: Repo.posts().filter { Find.postHit(it, qt) }.map { it.optString("id") })
        .mapNotNull { Repo.post(it) }.take(6))
    val order = if (qt.length < 2) emptyList() else (index.filter { Find.has(it.title + " " + it.sub + " " + it.words, nq) }.map { it.id } + srvPlaces).distinct()
    val places = order.mapNotNull { id -> index.firstOrNull { it.id == id } }
    val pages = places.filter { it.group == "pages" }.take(5)
    val sets = places.filter { it.group == "set" }.take(6)
    val people = if (qt.length < 2) emptyList() else Find.people().filter { Find.has(listOf(Find.shown(it), it.optString("username"), it.optString("email"), it.optString("role"), Find.staff(it).let { r -> if (r.isNotEmpty()) T["s.r38.role.$r"] else "" }).joinToString(" "), nq) }.take(5)
    fun openPost(id: String) { Sem.picked(qt, id); close(); st.go(Screen.Post(id)) }
    fun first() {
        when {
            posts.isNotEmpty() -> openPost(posts[0].optString("id"))
            pages.isNotEmpty() -> { close(); pages[0].go() }
            sets.isNotEmpty() -> { close(); sets[0].go() }
            people.isNotEmpty() -> if (Find.opens(people[0])) { close(); st.go(Screen.Page("person", people[0].optString("id"))) } else who = people[0]
        }
    }
    who?.let { u ->
        val n = Repo.posts().count { it.optString("byId") == u.optString("id") }
        AlertDialog(onDismissRequest = { who = null }, confirmButton = { TextButton({ who = null }) { Text(T["s.common.close"]) } },
            title = { Text(Find.shown(u)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(Find.sub(u), u.optString("company")).filter { it.isNotBlank() }.forEach { Text(it) }
                Text(if (n == 1) T["s.cat.posts1"] else T["s.p.moreBy", "n" to n])
            } })
    }
    Column(Modifier.padding(12.dp)) {
        SearchField(q, { q = it.take(200); Find.lastQ = q }, T["s.gs.ph"], focus = focus, onGo = { first() })
        LazyColumn(Modifier.heightIn(max = 420.dp), contentPadding = PaddingValues(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (qt.length < 2) item {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.TravelExplore, null, tint = k.muted, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                    Text(T["s.gs.hint"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                }
            }
            @Composable fun Head(s: String) = Text(s, style = MaterialTheme.typography.labelLarge, color = k.muted, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp, start = 4.dp))
            @Composable fun Line(icon: ImageVector, tone: Color, title: String, sub: String, go: () -> Unit) =
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).clickable(onClick = go).padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(tone.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = tone, modifier = Modifier.size(19.dp)) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = k.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            // the tones of the bell's rows on the site (notify2_block.js): blue, green, amber
            val blue = Color(0xFF3B82C4); val green = Color(0xFF2F9A5D); val amber = Color(0xFFC98A12)
            if (posts.isNotEmpty()) { item { Head(T["s.gs.posts"]) }; items(posts, key = { "p:" + it.optString("id") }) { p ->
                Line(typeIcon(p.optString("type")), blue, p.optString("title"), T["type." + p.optString("type")]) { openPost(p.optString("id")) } } }
            if (pages.isNotEmpty()) { item { Head(T["s.gs.pages"]) }; items(pages, key = { it.id }) { x -> Line(x.icon, green, x.title, "") { close(); x.go() } } }
            if (sets.isNotEmpty()) { item { Head(T["s.gs.set"]) }; items(sets, key = { it.id }) { x ->
                Line(if (x.id.startsWith("site:")) Icons.AutoMirrored.Outlined.OpenInNew else x.icon, amber, x.title, x.sub) { close(); x.go() } } }
            if (people.isNotEmpty()) { item { Head(T["s.gs.people"]) }; items(people, key = { "u:" + it.optString("id") }) { u ->
                Line(Icons.Outlined.Person, blue, Find.shown(u), Find.sub(u)) { if (Find.opens(u)) { close(); st.go(Screen.Page("person", u.optString("id"))) } else who = u } } }
            if (qt.length >= 2 && asked == qt && posts.isEmpty() && places.isEmpty() && people.isEmpty()) item {
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.SearchOff, null, tint = k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                    Text(T["s.gs.none"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                }
            }
        }
    }
}

/** The card's frame: the bell's (App.kt), wider for a field. */
@Composable
fun FindFrame(content: @Composable () -> Unit) {
    val k = LocalLook.current
    Box(Modifier.padding(horizontal = 8.dp).fillMaxWidth().widthIn(max = 440.dp)
        .shadow(8.dp, RoundedCornerShape(k.rs)).clip(RoundedCornerShape(k.rs)).background(k.solid)
        .border(1.dp, k.line, RoundedCornerShape(k.rs))) { content() }
}
