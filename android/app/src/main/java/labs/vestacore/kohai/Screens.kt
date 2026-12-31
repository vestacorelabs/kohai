package labs.vestacore.kohai

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.ChecklistRtl
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

private fun norm(s: String) = s.lowercase().replace(Regex("[֑-ׇ]"), "")

/** A short line under a title, in the muted color. */
@Composable
private fun Muted(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = LocalLook.current.muted, modifier = modifier)

/** A notice in a soft color (offline, waiting posts, the notification permission). */
@Composable
private fun Notice(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, warn: Boolean = false, action: (@Composable () -> Unit)? = null) {
    val k = LocalLook.current
    Panel(tone = if (warn) k.warnBg else k.tonal, pad = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (warn) k.warn else k.onTonal, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = if (warn) k.warn else k.onTonal, modifier = Modifier.weight(1f))
        }
        action?.invoke()
    }
}

/** The back arrow, a title and actions: the bar of a page opened over the tabs. */
@Composable
private fun PageBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    val k = LocalLook.current
    Column {
        Row(Modifier.fillMaxWidth().barBlend(k, top = true).padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, T["back"], tint = k.text) }
            Text(title, style = MaterialTheme.typography.titleMedium, color = k.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            actions()
        }
    }
}

// ------------------------------------------------------------ home and saved

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTab(st: AppState, saved: Boolean) {
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val k = LocalLook.current
    var q by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("new") }   // the order of the list, as on the site: newest, most votes, saved the most calls
    var refreshing by remember { mutableStateOf(false) }
    LaunchedEffect(st.homeSeed) { st.homeSeed?.let { (kind, v) -> if (kind == "cat") { cat = v; q = "" } else { q = v; cat = "" }; st.homeSeed = null } }
    val scope = rememberCoroutineScope()
    val cats = Repo.cats()
    val nq = norm(q.trim())
    // Saved has three lists, as on the site: saved, opened lately, and where I pressed "This solved it"
    var stab by remember { mutableStateOf("saved") }
    val all = if (!saved) Repo.posts() else when (stab) {
        "recent" -> Repo.D.optJSONArray("recent")?.let { a -> (0 until a.length()).mapNotNull { Repo.post(a.optString(it)) }.filter { !Repo.trashed(it.optString("id")) } } ?: emptyList()
        "solved" -> Repo.posts().filter { Repo.D.optJSONObject("solved")?.optInt(it.optString("id")) == 1 }
        else -> Repo.posts().filter { Repo.marked(it.optString("id")) }
    }
    val types = listOf("guide", "question", "issue", "file").filter { t -> all.any { it.optString("type") == t } }
    val posts = sortPosts(all.filter { p ->
        (cat.isEmpty() || Repo.catOf(p) == cat) && (type.isEmpty() || p.optString("type") == type) &&
            Find.postHit(p, q)
    }, sort)
    // the onboarding card only for someone in onboarding (an admin who builds the path is not)
    val pub = Repo.isPublic && !saved
    val inField = if (pub) all.filter { cat.isEmpty() || Repo.catOf(it) == cat } else emptyList()
    val waiting = if (pub && type.isEmpty() && nq.isEmpty()) inField.filter { pubOpen(it) }.take(8) else emptyList()
    val path = if (!saved && !Repo.isPublic && Repo.D.optJSONObject("onboard")?.has(Repo.me) == true) Repo.myPath() else emptyList()
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = { scope.launch { refreshing = true; st.sync(); refreshing = false } }) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, if (saved) 24.dp else 110.dp), verticalArrangement = Arrangement.spacedBy(if (pub) 0.dp else 10.dp)) {
            item {
                Column(Modifier.padding(bottom = if (pub) 10.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (pub) PubHomeHead(cat, inField.size) else Column {
                        Text(if (saved) T["saved"] else if (Repo.isPublic) T["public"] else Repo.orgName(T.lang),
                            style = MaterialTheme.typography.headlineSmall.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Muted(T["home.count", "n" to posts.size])
                    }
                    if (st.offline) Notice(T["offline"], Icons.Outlined.CloudOff, warn = true)
                    Repo.pending().takeIf { it > 0 }?.let { Notice(T["pending", "n" to it], Icons.Outlined.CloudOff, warn = true) }
                    // posts that wait for my approval (public_block.js)
                    if (!saved && (Repo.can("curate") || Repo.isAdmin())) Repo.posts().filter { (it.optInt("pending", 0) == 1 || it.optBoolean("pending")) && it.optString("byId") != Repo.me }.takeIf { it.isNotEmpty() }?.let { w ->
                        Panel(pad = PaddingValues(12.dp)) {
                            PanelTitle(T["s.r38.waitT"], Icons.Outlined.HourglassTop)
                            Text(if (w.size == 1) T["s.r38.wait1"] else T["s.r38.waitN", "n" to w.size], style = MaterialTheme.typography.bodySmall, color = k.muted)
                            w.take(8).forEach { x -> Row(Modifier.fillMaxWidth().clickable { st.go(Screen.Post(x.optString("id"))) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(x.optString("title"), style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = Side)
                                Icon(Icons.Outlined.ChevronRight, null, tint = k.muted) } }
                        }
                    }
                    if (!saved) Repo.refused().forEach { x ->
                        val p = x.optJSONObject("p") ?: return@forEach
                        val why = x.optJSONArray("why")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
                        Panel(tone = k.warnBg, pad = PaddingValues(12.dp)) {
                            Text(T["refused.t"], style = MaterialTheme.typography.titleSmall, color = k.warn)
                            Text(p.optString("title"), style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto, fontWeight = FontWeight.Medium), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(deniedText(why), style = MaterialTheme.typography.bodyMedium, color = k.text)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton({ Repo.seed = x; st.go(Screen.New) }) { Text(T["refused.fix"]) }
                                TextButton({ Repo.dropRefused(p.optString("id")); st.changed() }) { Text(T["refused.drop"], color = k.muted) }
                            }
                        }
                    }
                    if (path.isNotEmpty()) {
                        val done = path.count { Repo.status(it.optString("id")) == "done" }
                        if (done < path.size) PathCard(done, path.size, path.firstOrNull { Repo.status(it.optString("id")) != "done" }) { st.tab("onb") }
                    }
                    // practice someone gave me: say what it is, who sent it and what to do
                    if (!saved && q.isBlank() && (givenToMe().isNotEmpty() || reviewsToCheck().isNotEmpty())) Panel(onClick = { st.go(Screen.Page("learn")) }) {
                        val given = givenToMe(); val checks = reviewsToCheck().size
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(k.tonal), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Quiz, null, tint = k.onTonal, modifier = Modifier.size(22.dp)) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                if (given.isNotEmpty()) {
                                    Text(if (given.size == 1) T["given.t"] else T["given.many", "n" to given.size], style = MaterialTheme.typography.labelLarge, color = k.primary)
                                    val (d, a) = given.first()
                                    Text(d.optString("title"), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(T["s.r22.by", "n" to a.optString("by")], style = MaterialTheme.typography.bodySmall, color = k.muted)
                                }
                                if (checks > 0) Text(T["s.r22.qT"] + " · " + checks, style = MaterialTheme.typography.bodySmall, color = k.primary)
                            }
                            Text(T["given.go"], style = MaterialTheme.typography.labelLarge, color = k.primary)
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = k.primary)
                        }
                    }
                    // "For you", as on the site's home: when nothing is searched or filtered and no onboarding card is shown
                    if (!saved && q.isBlank() && cat.isEmpty() && path.isEmpty()) ForYouCard(st)
                    // the search is the magnifier next to the bell.
                    // A tag opened from a post still filters the list here: it shows as a chip that clears it.
                    if (!saved && q.isNotBlank()) Row { KChip(q, true, icon = Icons.Rounded.Close) { q = "" } }
                    // saved, opened lately, solved: the Saved tab's own lists, never on the home
                    // 
                    else if (saved) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("saved", "recent", "solved").forEach { x -> KChip(T["s.saved.t.$x"], stab == x) { stab = x; cat = ""; type = "" } } }
                    if (cats.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KChip(if (pub) T["r32.allF"] else T["all"], cat.isEmpty(), icon = Icons.Rounded.GridView) { cat = "" }
                        cats.forEach { c ->
                            val id = c.optString("id")
                            val n = all.count { Repo.catOf(it) == id }
                            KChip(Repo.name(c, T.lang), cat == id, icon = fieldIcon(c), count = n.takeIf { it > 0 }) { cat = if (cat == id) "" else id }
                        }
                    }
                    if (types.size > 1 || (!pub && all.size > 1)) Row(Modifier.tourTarget("types").horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!pub && all.size > 1) SortButton(sort) { sort = it }
                        if (types.size > 1) {
                            KChip(T["types.all"], type.isEmpty()) { type = "" }
                            types.forEach { t -> KChip(T["type.$t"], type == t, icon = typeIcon(t)) { type = if (type == t) "" else t } }
                        }
                    }
                    if (waiting.isNotEmpty()) PubHelpStrip(waiting) { st.go(Screen.Post(it)) }
                }
            }
            if (posts.isEmpty()) item {
                // a search that found nothing is kept for the editors, as on the site:
                // after 2.5 seconds without typing, once per search, not in the public network
                if (!saved && !Repo.isPublic && q.trim().length >= 3) androidx.compose.runtime.LaunchedEffect(q) {
                    kotlinx.coroutines.delay(2500); val w = q.trim()
                    // the server checks and keeps the search; the editors get it with the next refresh
                    val have = Repo.D.optJSONArray("misses")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
                    if (w !in have) st.io { Net.post("/api/miss", JSONObject().put("q", w)) }
                }
                if (!saved && nq.isEmpty() && cat.isEmpty() && type.isEmpty() && Repo.posts().isEmpty()) {
                    // a new organization: what goes here and the first step,
                    // and for administrators the first steps with the sample content, as on the site's home
                    Panel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lightbulb, null, tint = k.primary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(T["home.emptyT"], style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                        }
                        Text(T["home.emptyP"], color = k.muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
                        KButton({ st.go(Screen.New) }, Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(T["home.emptyGo"])
                        }
                    }
                    if (Repo.isAdmin()) { Spacer(Modifier.height(12.dp)); ReadyPanels(st) }
                } else
                Text(if (nq.isNotEmpty()) T["noneQ", "q" to q] else if (saved) T[when (stab) { "recent" -> "s.saved.emptyRecent"; "solved" -> "s.saved.emptySolved"; else -> "s.saved.empty" }] else T["none"], color = k.muted, modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
                    textAlign = TextAlign.Center)
            }
            if (pub) { val rows = posts.distinctBy { it.optString("id") }
                items(rows.size, key = { "p:" + rows[it].optString("id") }) { i -> val p = rows[i]; PubPostRow(p, i == 0, i == rows.size - 1) { if (nq.isNotEmpty()) Sem.picked(q, p.optString("id")); st.go(Screen.Post(p.optString("id"))) } } }
            else items(posts.distinctBy { it.optString("id") }, key = { "p:" + it.optString("id") }) { p -> PostCard(p, st) { if (nq.isNotEmpty()) Sem.picked(q, p.optString("id")); st.go(Screen.Post(p.optString("id"))) } }
            // by meaning: what the words did not find (the same as the site)
            if (!saved && nq.isNotEmpty()) item(key = "sem") { SemSearch(q, posts.map { it.optString("id") }.toSet()) { Sem.picked(q, it); st.go(Screen.Post(it)) } }
        }
    }
}

/** The onboarding card: deep blue like the site's path card (Nothing: outlined in the primary). */
@Composable
private fun PathCard(done: Int, total: Int, next: JSONObject?, open: () -> Unit) {
    val k = LocalLook.current
    val solid = !k.outlined
    val bg = if (solid) (if (k.dark) Color(0xFF12305E) else Deep) else k.surface
    val fg = if (solid) Color.White else k.text
    val shape = RoundedCornerShape(k.r)
    Column(Modifier.fillMaxWidth().clip(shape).background(bg).then(if (!solid) Modifier.border(1.dp, k.primary, shape) else Modifier)
        .clickable { open() }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.School, null, tint = fg); Spacer(Modifier.width(8.dp))
            Text(T["home.path"], style = MaterialTheme.typography.titleMedium, color = fg, modifier = Modifier.weight(1f))
            Text(T["onb.prog", "a" to done, "b" to total], style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = fg)
        }
        LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = if (solid) Sky else k.primary, trackColor = if (solid) Color.White.copy(alpha = .22f) else k.line)
        next?.let { n ->
            val ref = n.optString("ref").takeIf { r -> r.isNotEmpty() }?.let { r -> Repo.post(r) }
            Text(ref?.optString("title") ?: n.optString(T.lang).ifEmpty { n.optString("en") }, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto),
                color = fg.copy(alpha = .9f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A post as on the site's cards: the category and the type above, the title, who and when, and what is special to the type. */
@Composable
fun PostCard(p: JSONObject, st: AppState? = null, open: () -> Unit) {
    val k = LocalLook.current
    val type = p.optString("type")
    val id = p.optString("id")
    val catObj = Repo.cats().firstOrNull { it.optString("id") == Repo.catOf(p) }
    Panel(edge = k.typeColor(type), onClick = open) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TypeMark(type)
                if (catObj != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(fieldIcon(catObj), null, tint = k.muted, modifier = Modifier.size(15.dp))
                    Text(Repo.name(catObj, T.lang), style = MaterialTheme.typography.labelMedium, color = k.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.weight(1f))
                if (Repo.marked(id)) Icon(Icons.Filled.Bookmark, T["post.saved"], tint = k.primary, modifier = Modifier.size(18.dp))
            }
            Text(p.optString("title"), style = MaterialTheme.typography.titleMedium.copy(textDirection = Auto), color = k.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Muted(listOf(Repo.byOf(p), Repo.dshow(p.optString("d"))).filter { it.isNotEmpty() }.joinToString(" · "))
                UnitPill(p)   // the unit a post is limited to, as on the site's cards
            }
            p.optJSONArray("pics")?.optString(0)?.takeIf { it.isNotEmpty() }?.let { Pic(it, Modifier.padding(top = 2.dp), maxPx = 900) }
            TagChips(p)
            // the foot of the card, as on the site: what is special to the type, how many calls it saved, and the votes
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when (type) {
                    "guide" -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ChecklistRtl, null, tint = k.muted, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                        Text(T["post.steps", "n" to (p.optJSONArray("steps")?.length() ?: 0)], style = MaterialTheme.typography.labelMedium, color = k.muted) }
                    "issue" -> StatusPill(p.optBoolean("fixed"))
                    "question" -> AnswersLine(id)
                    else -> {}
                }
                val savedN = savedN(p)
                if (savedN > 0 && (type == "guide" || (type == "issue" && p.optBoolean("fixed")))) SavedPill(savedN)
                Spacer(Modifier.weight(1f))
                if (st != null) VoteBox(st, p)
            }
        }
    }
}

/** Solved in green, open in orange: the only places these colors appear. */
@Composable
private fun StatusPill(fixed: Boolean) {
    val k = LocalLook.current
    Row(Modifier.clip(RoundedCornerShape(k.rs)).background(if (fixed) k.okBg else k.warnBg).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(if (fixed) Icons.Outlined.TaskAlt else Icons.Outlined.Warning, null, tint = if (fixed) k.ok else k.warn, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(if (fixed) T["s.p.fixed"] else T["s.p.open"], color = if (fixed) k.ok else k.warn, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}

// ------------------------------------------------------------ one post

@Composable
fun PostScreen(st: AppState, id: String) {
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val k = LocalLook.current
    val p = Repo.post(id)
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var ans by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val prefs = remember { Prefs(ctx) }
    var ticks by remember(id) { mutableStateOf(prefs.doneSteps(id)) }
    LaunchedEffect(id) {
        st.io { Net.post("/api/seen", JSONObject().put("post", id)) }
        // opened lately, kept in the account like on the site (12 at most)
        if (Repo.post(id) != null && Repo.D.optJSONArray("recent")?.optString(0) != id) st.io { Repo.edit(listOf("recent")) { x ->
            val old = x.optJSONArray("recent") ?: org.json.JSONArray(); val a = org.json.JSONArray().put(id)
            for (i in 0 until old.length()) if (old.optString(i) != id && a.length() < 12) a.put(old.optString(i)); x.put("recent", a) } }
    }
    var del by remember { mutableStateOf(false) }
    fun act(keys: List<String>, change: (JSONObject) -> Unit) = scope.launch {
        val r = st.io { Repo.edit(keys, change) }.getOrNull(); st.changed()
        if (r?.ok != true) st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
    }
    var comment by remember { mutableStateOf("") }
    Scaffold(containerColor = Color.Transparent, topBar = {
        PageBar(p?.let { T["type.${it.optString("type")}"] } ?: "", { st.back() }) {
            if (p != null) IconButton({ scope.launch { st.io { Repo.toggleMark(id) }; st.changed() } }) {
                Icon(if (Repo.marked(id)) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, T["post.save"], tint = k.primary) }
            if (p != null && Repo.canEditPost(p) && !Repo.trashed(id)) {
                IconButton({ st.go(Screen.Page("edit", id)) }) { Icon(Icons.Outlined.Edit, T["s.ed.title"], tint = k.text) }
                IconButton({ del = true }) { Icon(Icons.Outlined.Delete, T["s.del.title"], tint = k.text) }
            }
            if (p != null) IconButton({
                val link = Net.base + "/?page=post&id=" + id
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, p.optString("title")).putExtra(Intent.EXTRA_TEXT, p.optString("title") + "\n" + link), T["post.share"]))
            }) { Icon(Icons.Outlined.Share, T["post.share"], tint = k.text) }
        }
    }) { pad ->
        if (p == null) { Box(Modifier.padding(pad)) { Centered { Text(T["post.gone"]) } }; return@Scaffold }
        val type = p.optString("type")
        if (del) DeleteDialog(st, p, { del = false }) { del = false; st.back() }
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberPageScroll("post:$id")).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Repo.D.optJSONObject("trash")?.optJSONObject(id)?.let { tr ->
                Notice(T["s.del.isTrashed", "n" to Repo.shownName(tr.optString("by"))], Icons.Outlined.Delete, warn = true) {
                    TextButton({ scope.launch {
                        val r = st.io { Repo.edit(listOf("trash")) { x -> x.getJSONObject("trash").remove(id) } }.getOrNull(); st.changed()
                        st.snack.showSnackbar(if (r?.ok == true) T["s.del.restored"] else T["err", "e" to (r?.err() ?: T["srv.off"])])
                    } }) { Text(T["s.del.restore"]) }
                }
            }
            // a post that waits for approval (public_block.js): the writer sees that it waits, who approves it approves it
            if (p.optInt("pending", 0) == 1 || p.optBoolean("pending")) Notice(T["s.rev.pendingLong"], Icons.Outlined.HourglassTop, warn = true) {
                if (Repo.can("curate") || Repo.isAdmin()) TextButton({ scope.launch {
                    val r = st.io { Repo.edit(listOf("extra")) { x -> val a = x.getJSONArray("extra"); for (i in 0 until a.length()) a.optJSONObject(i)?.takeIf { it.optString("id") == id }?.put("pending", 0) } }.getOrNull(); st.changed()
                    st.snack.showSnackbar(if (r?.ok == true) T["set.saved"] else T["err", "e" to (r?.err() ?: T["srv.off"])])
                } }) { Text(T["s.rev.approve"]) }
            }
            Panel(edge = k.typeColor(type)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TypeMark(type)
                    Text(p.optString("title"), style = MaterialTheme.typography.headlineSmall.copy(textDirection = Auto), color = k.text)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(if (Repo.isPublic) Repo.byOf(p) else p.optString("by"), 30.dp); Spacer(Modifier.width(8.dp))
                        Muted((if (Repo.isPublic) listOf(Repo.byOf(p), Repo.whoLine(p), Repo.dshow(p.optString("d"))) else listOf(T.who(p.optString("by")), p.optString("role"), p.optString("company"), Repo.dshow(p.optString("d")))).filter { it.isNotEmpty() }.joinToString(" · "))
                    }
                    editedLine(p)?.let { Muted(it) }
                    if (type == "issue") StatusPill(p.optBoolean("fixed"))
                    // votes and how many calls it saved, in the head of the post as on the site
                    if (!Repo.isPublic && (orgOn("votes") || savedN(p) > 0)) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VoteBox(st, p)
                        savedN(p).takeIf { it > 0 }?.let { SavedPill(it) }
                    }
                    p.optString("when").takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.muted) }
                    // what you need, as on the site (it was stored but never shown in the app)
                    p.optJSONArray("need")?.takeIf { it.length() > 0 }?.let { a ->
                        Text(T["s.p.need"], style = MaterialTheme.typography.labelLarge, color = k.text)
                        for (i in 0 until a.length()) Text("• " + a.optString(i), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
                    }
                    p.optString("body").takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text) }
                }
            }
            p.optJSONArray("pics")?.let { a -> for (i in 0 until a.length()) Pic(a.optString(i)) }
            p.optJSONArray("steps")?.let { steps ->
                if (steps.length() > 1) Row(verticalAlignment = Alignment.CenterVertically) {
                    Muted(T["post.stepsDone", "a" to ticks.size, "b" to steps.length()], Modifier.weight(1f))
                    if (ticks.isNotEmpty()) TextButton({ ticks = emptySet(); prefs.setDoneSteps(id, ticks) }) { Text(T["post.reset"]) }
                }
                if (steps.length() > 1) Muted(T["s.lk.stepsHint"])
                for (i in 0 until steps.length()) {
                    val s = steps.optJSONArray(i) ?: continue
                    val on = i in ticks
                    Panel(tone = if (on) k.okBg else null, pad = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StepNumber(i + 1, on) { ticks = if (on) ticks - i else ticks + i; prefs.setDoneSteps(id, ticks) }
                                Spacer(Modifier.width(10.dp))
                                Text(s.optString(1), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
                            }
                            s.optString(2).takeIf { it.isNotEmpty() }?.let { StepBody(it) }
                            // warning, tip, note and what should happen: the boxes the site shows (only the warning showed here before)
                            listOf(3 to "warn", 4 to "tip", 5 to "note", 6 to "result").forEach { (j, kind) -> s.optString(j).takeIf { it.isNotEmpty() && it != "null" }?.let { StepBox(kind, it) } }
                            Repo.stepPics(id, i).forEach { Pic(it) }
                            // "Mark as done" under each step, as on the site (the number does the same)
                            if (steps.length() > 1) Row(Modifier.clip(RoundedCornerShape(999.dp)).border(1.dp, if (on) k.ok else k.line, RoundedCornerShape(999.dp))
                                .clickable { ticks = if (on) ticks - i else ticks + i; prefs.setDoneSteps(id, ticks) }.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (on) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null, tint = if (on) k.ok else k.muted, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(T["s.r9.tick"], style = MaterialTheme.typography.labelMedium, color = if (on) k.ok else k.text)
                            }
                        }
                    }
                }
            }
            if (type == "issue") p.optString("fix").takeIf { it.isNotEmpty() }?.let {
                Panel(tone = k.okBg) {
                    Text(T["post.fix"], style = MaterialTheme.typography.titleSmall, color = k.ok)
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text)
                }
            }
            p.optString("fileData").takeIf { it.isNotEmpty() }?.let { f ->
                // fetched over the app's own connection (signed in, pinned certificate), then opened by the phone's viewer
                KOutlined({ scope.launch {
                    val r = st.io { Net.bytes(f) }.getOrNull()
                    if (r?.ok == true && r.bytes != null) try {
                        val name = p.optString("file").substringBeforeLast(" ").substringBeforeLast(" ").ifEmpty { "file" }.replace(Regex("[^\\p{L}\\p{N}._-]"), "_")
                        val out = File(File(ctx.cacheDir, "photos").apply { mkdirs() }, name); out.writeBytes(r.bytes)
                        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", out)
                        val mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"
                        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    } catch (e: Exception) { st.snack.showSnackbar(T["post.noViewer"]) }
                    else st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
                } }, Modifier.fillMaxWidth()) { Text(T["post.file"]) } }
            if (type == "file" && p.optString("fileData").isEmpty()) Muted(listOf(p.optString("file"), T["s.p.noFile"]).filter { it.isNotEmpty() }.joinToString(" · "))
            // each tag is a button that opens the home list filtered by it, as on the site
            p.optJSONArray("tags")?.takeIf { it.length() > 0 }?.let { tg -> Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until tg.length()) { val tag = tg.optString(i)
                    Text("#$tag", style = MaterialTheme.typography.labelLarge.copy(textDirection = Auto), color = k.onTonal,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(k.tonal).clickable { st.showHome("tag", tag) }.padding(horizontal = 12.dp, vertical = 8.dp)) } } }
            p.optJSONArray("vids")?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.let { VideoButton(it, i + 1) } }
            p.optJSONArray("links")?.let { a -> if (a.length() > 0) Panel {
                PanelTitle(T["post.links"], Icons.Outlined.Link)
                for (i in 0 until a.length()) a.optJSONObject(i)?.let { l ->
                    Text(l.optString("t").ifEmpty { l.optString("u") }, color = k.primary, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.fillMaxWidth().clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(l.optString("u")))) }.padding(vertical = 8.dp))
                }
            } }
            if (type == "question") {
                val acc = Repo.D.optJSONObject("accept")?.optString(id)
                val list = Repo.answers(id)
                // the answers as the site shows them: the one that worked first, then by votes; who marked it; a vote on each
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(T["s.p.answers", "n" to list.size], style = MaterialTheme.typography.titleMedium, color = k.text)
                    if (!acc.isNullOrEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = k.ok, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                        Text(T["s.p.solved"], color = k.ok, style = MaterialTheme.typography.labelLarge) }
                }
                if (list.isEmpty()) Panel(pad = PaddingValues(12.dp)) { Muted(T["s.p.waiting"]) }
                val mayAccept = p.optString("byId") == Repo.me || p.optString("uid") == Repo.me || (p.optString("by") == Repo.meUser()?.optString("display"))
                list.sortedWith(compareByDescending<JSONObject> { it.optString("id") == acc }.thenByDescending { ansVotes(it) }).forEach { a ->
                    val ok = acc == a.optString("id")
                    Panel(tone = if (ok) k.okBg else null, pad = PaddingValues(12.dp)) {
                        if (ok) Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = k.ok, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text(T["s.ans.accepted"], color = k.ok, style = MaterialTheme.typography.labelLarge); Spacer(Modifier.width(8.dp))
                            Muted(T["s.ans.acceptedBy", "n" to Repo.byOf(p)]) }
                        Text(a.optString("text"), style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnsVoteBox(st, a)
                            Muted("${Repo.byOf(a)} · ${Repo.dshow(a.optString("d"))}", Modifier.weight(1f))
                        }
                        if (mayAccept) TextButton({ act(listOf("accept")) { x -> x.getJSONObject("accept").put(id, if (ok) "" else a.optString("id")) } }) {
                            Text(if (ok) T["s.ans.unaccept"] else T["s.ans.accept"]) }
                    }
                }
                if (Repo.D.optJSONObject("org")?.optInt("answering", 1) != 0) {
                    OutlinedTextField(ans, { ans = it }, colors = fieldColors(), label = { Text(T["s.ans.write"]) }, placeholder = { Text(T["s.ans.ph"]) }, modifier = Modifier.fillMaxWidth(), minLines = 2,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                    KButton({ busy = true; scope.launch {
                        val r = st.io { Repo.answer(id, ans.trim(), T.lang) }.getOrNull()
                        busy = false
                        if (r?.ok == true) { ans = ""; st.changed() } else st.snack.showSnackbar(T["new.denied", "e" to (r?.err() ?: T["srv.off"])])
                    } }, Modifier.fillMaxWidth(), enabled = !busy, blank = ans.isBlank()) { Text(T["s.ans.send"]) }
                }
            }
            // "This solved it": counted on the post as calls it saved, as on the site
            val solved = Repo.D.optJSONObject("solved")?.optInt(id) == 1
            Panel(tone = if (solved) k.okBg else null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        if (solved) Text(T["s.p.solvedDone"], color = k.ok, style = MaterialTheme.typography.labelLarge)
                        (p.optInt("saved") + if (solved) 1 else 0).takeIf { it > 0 }?.let { n -> Muted(T["s.p.saved", "n" to n]) }
                    }
                    if (solved) TextButton({ act(listOf("solved")) { x -> x.getJSONObject("solved").put(id, 0) } }) { Text(T["cancel"]) }
                    else KOutlined({ act(listOf("solved")) { x -> x.getJSONObject("solved").put(id, 1) } }) {
                        Icon(Icons.Outlined.TaskAlt, null); Spacer(Modifier.width(6.dp)); Text(T["s.p.solvedBtn"]) }
                }
            }
            // comments
            val comments = Repo.D.optJSONObject("comments")?.optJSONArray(id)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONArray(it) } } ?: emptyList()
            Text(T["s.p.comments"] + (if (comments.isNotEmpty()) " (${comments.size})" else ""), style = MaterialTheme.typography.titleMedium, color = k.text, modifier = Modifier.padding(top = 6.dp))
            comments.forEach { c ->
                Panel(pad = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Avatar(if (Repo.isPublic) Repo.shownName(c.optString(0)) else c.optString(0), 28.dp); Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(Repo.shownName(c.optString(0)), style = MaterialTheme.typography.labelLarge.copy(textDirection = Auto), color = k.text)
                            Text(c.optString(1), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
                        }
                    }
                }
            }
            OutlinedTextField(comment, { comment = it.take(2000) }, colors = fieldColors(), label = { Text(T["s.p.addc"]) }, modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
            if (comment.isNotBlank()) KButton({
                val text = comment.trim(); comment = ""
                act(listOf("comments")) { x -> val all = x.getJSONObject("comments"); all.put(id, (all.optJSONArray(id) ?: org.json.JSONArray()).put(org.json.JSONArray().put(Repo.meUser()?.optString("display") ?: "").put(text))) }
            }, Modifier.fillMaxWidth()) { Text(T["send"]) }
            // the side column of the site's post page: who can read, who wrote, the sticker, a report
            AudiencePanel(p)
            AuthorPanel(p)
            StickerPanel(st, p)
            ReportPanel(st, p)
            SemRelated(id) { st.go(Screen.Post(it)) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** A step's number: tap to tick it. Nothing: outlined, in its dotted numbers. */
@Composable
private fun StepNumber(n: Int, on: Boolean, toggle: () -> Unit) {
    val k = LocalLook.current
    val m = Modifier.size(32.dp).clip(CircleShape).clickable { toggle() }
    Box(when {
        on -> m.background(k.ok)
        k.outlined -> m.border(1.dp, k.text, CircleShape)
        else -> m.background(k.primary)
    }, contentAlignment = Alignment.Center) {
        if (on) Icon(Icons.Outlined.Check, T["post.mark"], tint = Color.White, modifier = Modifier.size(18.dp))
        else Text("$n", color = if (k.outlined) k.text else k.onPrimary, style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont))
    }
}

// ------------------------------------------------------------ writing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewPostScreen(st: AppState) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cats = Repo.cats()
    // a post the server refused comes back as it was written, to be fixed and sent again
    val seed = remember { Repo.seed.also { Repo.seed = null } }
    val sp = seed?.optJSONObject("p")
    var type by remember { mutableStateOf(sp?.optString("type")?.takeIf { it.isNotEmpty() } ?: "guide") }
    var title by remember { mutableStateOf(sp?.optString("title") ?: "") }
    var body by remember { mutableStateOf(sp?.let { p -> if (p.has("steps")) Guide.text(p) else p.optString("body") } ?: "") }
    // photos of each step of a guide (index -> pictures), kept with a post the server sent back
    var stepPhotos by remember { mutableStateOf(seed?.optJSONObject("simg")?.let { o -> o.keys().asSequence().mapNotNull { key -> key.toIntOrNull()?.let { i -> i to (o.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()) } }.toMap() } ?: emptyMap<Int, List<String>>()) }
    var cat by remember { mutableStateOf(seed?.optString("cat")?.takeIf { it.isNotEmpty() } ?: if (Repo.isPublic) Repo.meUser()?.optString("field")?.takeIf { f -> cats.any { it.optString("id") == f } } ?: "" else "") }
    var vis by remember { mutableStateOf(sp?.optString("vis")?.takeIf { it == "org" || it == "unit" || it == "units" } ?: Repo.D.optJSONObject("org")?.optString("vis")?.takeIf { it == "org" || it == "unit" } ?: "unit") }
    // the units a post is limited to (the site's "Units I choose"), and the PDF of a "file" post
    var visUnits by remember { mutableStateOf(sp?.optJSONArray("units")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList<String>()) }
    var file by remember { mutableStateOf<PickedFile?>(null) }
    // the site's rules for who reads: one unit in the organization, or my unit is everyone, means the whole organization
    if (!Repo.isPublic) {
        val few = Repo.units().size < 2 || Repo.meUser()?.let { unitsOf(it).isEmpty() } == true || readersOf("unit", emptyList()) >= readersOf("org", emptyList())
        if ((vis == "unit" && few) || (vis == "units" && !canPickUnits())) vis = "org"
    }
    // photos, videos and links, as on the site
    val media = remember { MediaState().apply {
        sp?.optJSONArray("pics")?.let { a -> pics = (0 until a.length()).map { a.optString(it) }.filter { it.isNotEmpty() } }
        sp?.optJSONArray("vids")?.let { a -> vids = (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
        sp?.optJSONArray("links")?.let { a -> links = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { it.optString("t") to it.optString("u") } }
    } }
    var tags by remember { mutableStateOf(sp?.optJSONArray("tags")?.let { a -> (0 until a.length()).joinToString(", ") { a.optString(it) } } ?: "") }
    // a new post with something written in it asks before it is left
    LeaveGuard(st) { title.isNotBlank() || body.isNotBlank() || stepPhotos.isNotEmpty() }
    // without my name, on a public network: the choice of this post, starting from the one in the profile
    var anon by remember { mutableStateOf(sp?.let { it.optInt("anon") == 1 } ?: Repo.anonByDefault()) }
    var fixed by remember { mutableStateOf(sp?.optBoolean("fixed") ?: false) }
    var fix by remember { mutableStateOf(sp?.optString("fix") ?: "") }
    var err by remember { mutableStateOf(mapOf<String, String>()) }
    var busy by remember { mutableStateOf(false) }
    val types = listOf("guide", "issue", "file", "question").filter { Repo.D.optJSONObject("org")?.optJSONObject("types")?.optInt(it, 1) != 0 }
    fun publish() {
        val e = mutableMapOf<String, String>()
        if (title.isBlank()) e["title"] = T["new.needTitle"]
        val guide = if (type == "guide") Guide.parse(body) else null
        if (body.isBlank() && type != "question" && type != "file") e["body"] = T["new.needBody"]
        else if (guide != null && guide.steps.isEmpty()) e["body"] = T["new.needSteps"]
        if (cats.isNotEmpty() && cat.isEmpty()) e["cat"] = T["new.needCat"]
        if (type == "file" && file == null) e["file"] = T["s.nf.needFile"]
        if (!Repo.isPublic && vis == "units" && visUnits.isEmpty()) e["units"] = T["s.r10.v.none"]
        // what the content check blocks is not sent (the site's publish does the same before anything is saved)
        if (Check.scan(title + "\n" + body + "\n" + tags, Repo.isPublic).any { it.level == "block" }) e["check"] = T["s.chk.cant"]
        err = e; if (e.isNotEmpty()) return
        if (media.uploading > 0) { scope.launch { st.snack.showSnackbar(T["s.vid.wait"]) }; return }
        busy = true
        scope.launch {
            val p = Repo.build(Repo.Draft(type, title.trim(), body.trim(), cat, vis, null,
                tags = tags.split(",", "،").map { it.trim().trimStart('#') }.filter { it.isNotEmpty() }.distinct().take(8), fixed = fixed, fix = fix, guide = guide,
                units = visUnits, fileName = file?.let { it.name + " " + fsize(it.size) }.orEmpty(), fileData = file?.data.orEmpty(), anon = anon))
            media.into(p)
            val simg = if (guide == null) null else JSONObject().also { o -> stepPhotos.filter { it.key < guide.steps.size && it.value.isNotEmpty() }.forEach { (i, a) -> o.put(i.toString(), JSONArray(a.take(4))) } }
            val r = st.io { Repo.publish(p, cat, simg) }
            busy = false
            val res = r.getOrNull()
            when {
                res?.ok == true -> { sp?.let { Repo.dropRefused(it.optString("id")) }; st.changed(); st.backSaved(); st.go(Screen.Post(p.optString("id"))); st.snack.showSnackbar(T["new.done"]) }
                r.isFailure || res?.code == 401 || (res?.code ?: 0) >= 500 -> { sp?.let { Repo.dropRefused(it.optString("id")) }; Repo.queue(p, cat, simg); st.changed(); st.backSaved(); st.snack.showSnackbar(T["new.later"]) }
                else -> st.snack.showSnackbar(T["new.denied", "e" to (res?.let { deniedText(it) } ?: T["srv.off"])])
            }
        }
    }
    Scaffold(containerColor = Color.Transparent, snackbarHost = { KSnackHost(st.snack) }, topBar = { PageBar(T["s.r10.new.$type"], { st.back() }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(T["new.type"], style = MaterialTheme.typography.titleSmall, color = k.text)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        types.forEach { t -> KChip(T["type.$t"], type == t, icon = typeIcon(t)) { type = t } } }
                    // a Word document or a PDF into the form, as on the site (not on a public network)
                    if (!Repo.isPublic) ImportBox(st, "file" in types, { t, b -> type = "guide"; if (t.isNotEmpty()) title = t; body = b }) { f -> type = "file"; file = f; if (title.isBlank()) title = f.name.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "") }
                    OutlinedTextField(title, { title = it }, colors = fieldColors(), label = { Text(T["s.r10.t.$type"]) }, modifier = Modifier.fillMaxWidth(), isError = err.containsKey("title"),
                        supportingText = { err["title"]?.let { Text(it) } }, textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                    SemSimilar(title, body, type == "question", cat, { cat = it }, type) { st.go(Screen.Post(it)) }
                    OutlinedTextField(body, { body = it }, colors = fieldColors(), label = { Text(if (type == "guide") T["new.steps"] else T["new.body"]) }, minLines = if (type == "guide") 8 else 5,
                        modifier = Modifier.fillMaxWidth(), isError = err.containsKey("body"),
                        placeholder = { Text(if (type == "guide") T["s.steps.ph"] else T["new.bodyQ"]) },
                        supportingText = { Text(err["body"] ?: if (type == "guide") T["s.steps.help2"] else "") }, textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                    if (type == "guide") GuideHowTo { body = it }
                    if (type == "file") FilePick(st, file, err["file"]) { file = it }
                }
            }
            // the guide as it will be published, as it is typed, with a photo for each step
            if (type == "guide" && body.isNotBlank()) Panel {
                PanelTitle(T["new.preview"], Icons.Outlined.Visibility)
                GuidePreview(Guide.parse(body), stepPhotos, { i, a -> stepPhotos = stepPhotos + (i to a) }) { m -> scope.launch { st.snack.showSnackbar(m) } }
            }
            if (type == "issue") Panel {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KChip(T["s.p.open"], !fixed) { fixed = false }; KChip(T["s.p.fixed"], fixed) { fixed = true } }
                if (fixed) OutlinedTextField(fix, { fix = it }, colors = fieldColors(), label = { Text(T["s.p.fix"]) }, minLines = 2, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
            }
            Panel {
                // tags as bubbles, as on the site
                TagField(tags, { tags = it.take(400) }, Modifier.fillMaxWidth())
            }
            if (cats.isNotEmpty()) Panel {
                Text(if (Repo.isPublic) T["new.field"] else T["new.cat"], style = MaterialTheme.typography.titleSmall,
                    color = if (err.containsKey("cat")) MaterialTheme.colorScheme.error else k.text)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.forEach { c -> val id = c.optString("id"); KChip(Repo.name(c, T.lang), cat == id, icon = fieldIcon(c)) { cat = id } } }
                err["cat"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp)) }
            }
            if (Repo.isPublic) Panel {
                SwitchRow(T["s.new.anon"], anon, T["s.new.anonH", "n" to T["pv.anonName"]]) { anon = it }
                Repo.meUser()?.let { u ->
                    val me = JSONObject().put("by", u.optString("display")).put("role", u.optString("role")).put("company", u.optString("company")).put("anon", if (anon) 1 else 0)
                    Text(T["s.new.shownAs"] + " " + listOf(Repo.byOf(me), Repo.whoLine(me)).filter { it.isNotEmpty() }.joinToString(", "), style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted, modifier = Modifier.padding(top = 4.dp))
                }
            }
            if (!Repo.isPublic) Panel { WhoReads(vis, visUnits, err["units"]) { v, u -> vis = v; visUnits = u } }
            PostMedia(media) { m -> scope.launch { st.snack.showSnackbar(m) } }
            // the content check as a part of its own, read again as the text changes (the site's "Check and publish")
            Panel { CheckPanel(remember(title, body, tags) { Check.scan(title + "\n" + body + "\n" + tags, Repo.isPublic) }, err["check"], T[if (Repo.isPublic) "s.new.check" else "s.r10.s.check"]) }
            KButton({ publish() }, Modifier.fillMaxWidth(), enabled = !busy) { Text(T["s.r10.pub.$type"]) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun deniedText(r: Res): String = deniedText(Repo.denied(r))

/** What the server refused, in the site's words (srvDenied in server_block.js). */
fun deniedText(errs: List<String>): String {
    val c = errs.firstOrNull { it.startsWith("content:") }
    return when {
        errs.any { it.startsWith("code:") } -> T["s.chk.code.t"] + ". " + T["s.chk.code"]
        c != null -> T["s.srv.content", "x" to T["s." + c.removePrefix("content:") + ".t"]]
        errs.any { it == "tooBig" || it.contains("big") } -> T["s.srv.big"]
        errs.any { it.startsWith("extra:yt") } -> T["s.srv.ytOff"]
        errs.any { it.startsWith("extra:unitsPerm") } -> T["s.srv.unitsPerm"]
        else -> T["s.srv.denied"]
    }
}


// ------------------------------------------------------------ notifications

@Composable
fun NotesTab(st: AppState, popup: Boolean = false, close: () -> Unit = {}) {
    // the version goes up after the permission dialog and on every return to the app, so the notice goes away once allowed
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var tick by remember { mutableStateOf(0) }
    val allowed = Notes.allowed(KohaiApp.ctx)
    LaunchedEffect(tick) { st.io { Notes.list() }.getOrNull()?.let { list = it; st.unread = it.count { n -> !n.optBoolean("read") }; st.notesEmpty = it.isEmpty() } }
    LazyColumn(contentPadding = if (popup) PaddingValues(horizontal = 12.dp, vertical = 4.dp) else PaddingValues(14.dp, 14.dp, 14.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(if (popup) 6.dp else 8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // in the bell's card the title is centered, as its text
                Text(T["notes"], style = if (popup) MaterialTheme.typography.labelLarge else MaterialTheme.typography.headlineSmall, color = if (popup) k.muted else k.text, modifier = Modifier.weight(1f),
                    textAlign = if (popup && list.none { !it.optBoolean("read") }) TextAlign.Center else TextAlign.Start)
                if (list.any { !it.optBoolean("read") }) TextButton({ scope.launch { st.io { Net.post("/api/notes/read", JSONObject().put("all", true)) }; tick++ } }) { Text(T["notes.all"]) }
            }
        }
        if (!allowed) item {
            Notice(T["notes.why"], Icons.Outlined.NotificationsActive) {
                // on the tonal box: the box's own ink (in Nothing dark the primary color was light blue on near-white)
                TextButton({ st.askNotify?.invoke() }, Modifier.padding(top = 4.dp), colors = ButtonDefaults.textButtonColors(contentColor = k.onTonal)) {
                    Text(T["notes.allow"], fontWeight = FontWeight.SemiBold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline) }
            }
        }
        // in the bell's card: a small empty line with an icon, as other apps do
        if (list.isEmpty()) item {
            // centered in the small card, icon over the line
            // one small line, as the bell menus of other apps
            if (popup) Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                // the small bell stays at the side the language starts from; the line is centered
                Icon(Icons.Outlined.NotificationsNone, null, tint = k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(T["notes.none"], color = k.muted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
            else Text(T["notes.none"], color = k.muted, modifier = Modifier.fillMaxWidth().padding(top = 28.dp), textAlign = TextAlign.Center) }
        val dayStart = java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0) }.timeInMillis / 1000
        fun secs(n: JSONObject) = n.optLong("ts").let { if (it > 10_000_000_000L) it / 1000 else it }
        val (today, before) = list.partition { secs(it) >= dayStart }
        listOf(T["notes.today"] to today, T["notes.earlier"] to before).filter { it.second.isNotEmpty() }.forEach { (h, part) ->
            item(key = "h:$h") { Text(h, style = MaterialTheme.typography.labelLarge, color = k.muted, modifier = Modifier.padding(top = 8.dp)) }
            items(part.withIndex().toList(), key = { (i, n) -> "n:" + n.optString("id").ifEmpty { "i$i" } + ":" + i }) { (_, n) ->
                val unread = !n.optBoolean("read")
                Panel(tone = if (unread) k.tonal else null, pad = PaddingValues(if (popup) 9.dp else 12.dp), onClick = {
                    scope.launch { st.io { Net.post("/api/notes/read", JSONObject().put("ids", org.json.JSONArray().put(n.optString("id")))) } }
                    close(); openNote(st, n)
                }) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 7.dp).size(8.dp).clip(CircleShape).background(if (unread) (if (k.inkOn) k.onTonal else k.primary) else Color.Transparent))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(n.optString("text"), style = (if (popup) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium).copy(textDirection = Auto),
                                color = if (unread) k.onTonal else k.text, maxLines = if (popup) 3 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
                            Muted(ago(n.optLong("ts")))
                        }
                    }
                }
            }
        }
    }
}

fun ago(ts: Long): String {
    val s = System.currentTimeMillis() / 1000 - (if (ts > 10_000_000_000L) ts / 1000 else ts)
    return when { s < 60 -> T["ago.now"]; s < 3600 -> T["ago.m", "n" to s / 60]; s < 86400 -> T["ago.h", "n" to s / 3600]; else -> T["ago.d", "n" to s / 86400] }
}

/** Every notification opens where it belongs,
 *  as the site's nt2Go (public_block.js): a post opens the post,
 *  onboarding tasks the onboarding tab, practice and reviews the practice page, and a message to the admins or a
 *  security event a window with its details and the way to act on it. */
fun openNote(st: AppState, n: JSONObject) {
    val kind = n.optString("k")
    val link = n.optString("link")
    when {
        link.contains("page=post") -> openLink(st, link)
        kind == "contact" || kind == "secAlert" -> st.noteDetail = n
        kind.startsWith("task") || kind == "sureWrong" -> st.reset(Screen.Main("onb"))
        kind == "drillSet" || kind.startsWith("review") -> st.go(Screen.Page("learn"))
        link.isNotEmpty() -> openLink(st, link)
        else -> st.noteDetail = n
    }
}

@Composable
fun NoteDetail(st: AppState, n: JSONObject) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val sec = n.optString("k") == "secAlert"
    val who = n.optString("from").takeIf { it.isNotEmpty() }?.let { id -> Repo.list("users").firstOrNull { it.optString("id") == id } }
    val close = { st.noteDetail = null }
    AlertDialog(onDismissRequest = close,
        icon = { Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(k.tonal), contentAlignment = Alignment.Center) {
            Icon(if (sec) Icons.Outlined.GppMaybe else Icons.Outlined.SupportAgent, null, tint = k.onTonal, modifier = Modifier.size(28.dp)) } },
        title = { Text(T[if (sec) "s.r38.nt.secT" else "s.r38.nt.msgT"]) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val by = n.optString("who")
            if (by.isNotEmpty() && !sec) Row { Text(T["s.r38.nt.from"], color = k.muted, modifier = Modifier.width(72.dp)); Text(by, color = k.text, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto)) }
            Row { Text(T["s.r38.nt.when"], color = k.muted, modifier = Modifier.width(72.dp)); Text(ago(n.optLong("ts")), color = k.text) }
            if (!sec) Text(T["s.r38.nt.msg"], style = MaterialTheme.typography.labelLarge, color = k.text)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(k.surface2).padding(12.dp)) {
                Text(if (sec) n.optString("text") else n.optString("x"), color = k.text, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto)) }
            if (!sec && who != null) {
                if (Repo.isAdmin()) KOutlined({ close(); st.go(Screen.Page("person", who.optString("id"))) }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Person, null); Spacer(Modifier.width(6.dp)); Text(T["s.r38.nt.person"]) }
                val mail = who.optString("email")
                if (mail.isNotEmpty()) KOutlined({ runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_SENDTO,
                        Uri.parse("mailto:" + mail + "?subject=" + Uri.encode(T["s.r38.nt.mailS"])))) }; close() }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Mail, null); Spacer(Modifier.width(6.dp)); Text(T["s.r38.nt.mail"]) }
            }
            if (sec && Repo.isAdmin()) KOutlined({ close(); st.go(Screen.Page("site", "sec.t")) }, Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.GppMaybe, null); Spacer(Modifier.width(6.dp)); Text(T["s.r38.nt.secGo"]) }
        } },
        confirmButton = { TextButton(close) { Text(T["s.r38.nt.close"]) } })
}

/** A path inside Kohai ("?page=post&id=x", "#onboarding") opens in the app; the rest on the site. */
fun openLink(st: AppState, link: String) {
    val q = Uri.parse("https://x/" + link.trimStart('/'))
    when {
        q.getQueryParameter("page") == "post" && q.getQueryParameter("id") != null -> st.go(Screen.Post(q.getQueryParameter("id")!!))
        link.contains("onboarding") -> st.reset(Screen.Main("onb"))
        else -> st.reset(Screen.Main("home"))
    }
}

// ------------------------------------------------------------ me: the profile is in Profile.kt

/** The theme, light or dark, and the language: kept in the account (the site uses the same), shown at once. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeLook(st: AppState) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val u = Repo.meUser()
    fun setMine(field: String, value: String) {
        when (field) { "theme" -> st.look = value; "mode" -> st.theme = value; "lang" -> T.follow(value) }
        Prefs(ctx).apply { if (field == "theme") look = value; if (field == "mode") theme = value }
        Repo.showMine(field, value)
        scope.launch {
            val r = st.io { Repo.setMine(field, value) }.getOrNull()
            st.changed()
            if (r?.ok != true) st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
        }
    }
        Panel {
            PanelTitle(T["me.theme"], Icons.Outlined.Palette)
            Text(T["me.look"], style = MaterialTheme.typography.labelLarge, color = k.muted)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LOOKS.forEach { (key, label) -> KChip(label, st.look == key) { setMine("theme", key) } } }
            Spacer(Modifier.height(12.dp))
            Text(T["me.mode"], style = MaterialTheme.typography.labelLarge, color = k.muted)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("device" to "theme.system", "light" to "theme.light", "dark" to "theme.dark").forEach { (key, label) ->
                    KChip(T[label], st.theme == key, icon = if (key == "dark") Icons.Outlined.DarkMode else if (key == "light") Icons.Outlined.Lightbulb else null) { setMine("mode", key) } } }
            Spacer(Modifier.height(12.dp))
            Text(T["me.langT"], style = MaterialTheme.typography.labelLarge, color = k.muted)
            Spacer(Modifier.height(6.dp))
            // English or Hebrew, nothing else: English until the person picks Hebrew (a project rule
            val lang = if (u?.optString("lang") == "he") "he" else "en"
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (if (lang == "he") listOf("he", "en") else listOf("en", "he")).forEach { key -> KChip(T["lang.$key"], lang == key) { setMine("lang", key) } } }
        }
}


/* a step's text: a line in Latin letters only is a command, shown as its own left-to-right code line (as on the site: "net stop spooler" and the next commands ran into one line) */
private val CMD = Regex("^[\\x20-\\x7E]+$")
@Composable
fun StepBody(text: String) {
    val k = LocalLook.current
    val parts = mutableListOf<Pair<Boolean, String>>()
    for (l in text.split("\n")) {
        val cmd = CMD.matches(l) && l.any { it.isLetter() } && text.contains("\n")
        if (!cmd && parts.isNotEmpty() && !parts.last().first) parts[parts.size - 1] = false to (parts.last().second + "\n" + l) else parts += cmd to l
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((cmd, l) in parts) {
            if (cmd) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(l, Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(k.muted.copy(alpha = .12f)).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr), color = k.text, softWrap = false)
            } else Text(l, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
        }
    }
}
