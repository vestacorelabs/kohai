package labs.vestacore.kohai

import kotlinx.coroutines.flow.first
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.AllInbox
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.PhoneMissed
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.CorporateFare
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/*
 * The screens that opened on the site until: practice and the quiz of
 * an onboarding item, my settings, about, and for managers the overview, people, units, the activity log, the emails,
 * the organization settings and QR stickers. They read the same state as the site and save through the same checks.
 */

@Composable
fun PageScreen(st: AppState, p: Screen.Page) {
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val k = LocalLook.current
    // signing up has the sign-in's own frame, with no page bar
    if (p.name == "register") { Box(Modifier.fillMaxSize()) { RegisterPage(st) }; return }
    val title = pageTitle(p.name, p.arg)
    Scaffold(containerColor = Color.Transparent, snackbarHost = { KSnackHost(st.snack) }, topBar = {
        Column {
            Row(Modifier.fillMaxWidth().barBlend(k, top = true).padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton({ st.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, T["back"], tint = k.text) }
                Text(title, style = MaterialTheme.typography.titleMedium.copy(textDirection = Auto), color = k.text, maxLines = 1,
                    // an English name in a Hebrew bar stays next to the arrow
                    textAlign = Side,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
        }
    }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) { PageBody(st, p.name, p.arg) }
    }
}

/** The pages of the menu, drawn inside the main frame like the tabs; the deeper ones (a drill, a quiz, a person) open over it. */
val MENU_PAGES = setOf("learn", "mine", "about", "overview", "people", "units", "log", "mails", "settings", "qr")

fun pageTitle(name: String, arg: String = ""): String = when (name) {
    "drill" -> Repo.list("drills").firstOrNull { it.optString("id") == arg }?.optString("title") ?: T["side.learn"]
    "quiz" -> T["quiz.t"]
    "person" -> if (arg == "new") T["s.users.add"] else Repo.user(arg)?.optString("display") ?: T["side.people"]
    "privacy" -> T["pv.t"]
    "pathedit" -> T["s.pe.edit"]
    "pathnew" -> T[if (arg == "job") "s.pt.addJob" else "s.pt.addUnit"]
    "stages" -> T["s.stg.title"]
    "pquiz" -> T["s.pe.quiz"]
    "review" -> T["s.lv.revTitle"]
    "read" -> T["s.lv.ph1"]
    "skills" -> T["s.lv.skills"]
    "teach" -> T["s.lv.teach"]
    "register" -> T["s.pn.regT"]
    "edit" -> T["s.ed.title"]
    "drilledit" -> T[if (arg.isEmpty()) "s.db.new" else "s.db.edit"]
    "site" -> T["s.${arg.substringBefore('#')}"]
    else -> T[when (name) { "learn" -> "s.dr.title"; "mine" -> "side.mine"; "about" -> "side.about"; "overview" -> "side.overview"
        "people" -> "side.people"; "units" -> "side.units"; "log" -> "side.log"; "mails" -> "side.mails"; "settings" -> "side.settings"
        "qr" -> "side.qr"; "packs" -> "s.pk.t"; else -> "home" }]
}

@Composable
fun PageBody(st: AppState, name: String, arg: String = "") {
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    androidx.compose.runtime.CompositionLocalProvider(LocalPageKey provides "$name:$arg") {
        // a public network says so on every settings page
        if (Repo.isPublic && name in setOf("mine", "settings")) Column(Modifier.fillMaxSize()) {
            PublicWarn(admin = name == "settings", modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp))
            Box(Modifier.weight(1f)) { PageBodyIn(st, name, arg) }
        } else PageBodyIn(st, name, arg)
    }
}

@Composable
private fun PageBodyIn(st: AppState, name: String, arg: String) {
    when (name) {
        "learn" -> LearnPage(st)
        "drill" -> DrillPage(st, arg)
        "quiz" -> QuizPage(st, arg)
        "mine" -> MinePage(st)
        "about" -> AboutPage(st)
        "overview" -> OverviewPage(st)
        "people" -> PeoplePage(st)
        "person" -> PersonPage(st, arg)
        "units" -> UnitsPage(st)
        "log" -> LogPage()
        "mails" -> MailsPage(st)
        "settings" -> OrgSettingsPage(st, arg)
        "packs" -> PacksPage(st)
        "qr" -> StickerPage(st)
        "privacy" -> PrivacyPage(st)
        "pathedit" -> PathEditPage(st, arg)
        "pathnew" -> PathNewPage(st, arg)
        "stages" -> StagesPage(st)
        "pquiz" -> QuestionsPage(st, arg)
        "review" -> ReviewPage(st)
        "read" -> ReadPage(st, arg)
        "skills" -> SkillsPage()
        "teach" -> TeachPage(st)
        "register" -> RegisterPage(st)
        "edit" -> PostEditPage(st, arg)
        "drilledit" -> DrillEditPage(st, arg)
        "site" -> SiteWindow(st, "?page=settings", arg)
    }
}

/* Back returns to the same place on the page.
   The saved scroll alone was lost: the page is drawn again before its content is
   measured, so the position was cut to 0. The place is kept per page here and put back once the page is tall
   enough, within a second and a half. */
val LocalPageKey = androidx.compose.runtime.compositionLocalOf { "" }
object ScrollMemory { val at = HashMap<String, Int>() }

@Composable
fun rememberPageScroll(key: String = LocalPageKey.current): androidx.compose.foundation.ScrollState {
    val sc = rememberScrollState()
    if (key.isNotEmpty()) {
        androidx.compose.runtime.LaunchedEffect(key) {
            val target = ScrollMemory.at[key] ?: 0
            if (target > 0) kotlinx.coroutines.withTimeoutOrNull(1500) {
                androidx.compose.runtime.snapshotFlow { sc.maxValue }.first { it >= target }
                sc.scrollTo(target)
            } ?: sc.scrollTo(minOf(target, sc.maxValue))
        }
        androidx.compose.runtime.DisposableEffect(key) { onDispose { ScrollMemory.at[key] = sc.value } }
    }
    return sc
}

@Composable
private fun PageColumn(content: @Composable () -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        content(); Spacer(Modifier.height(4.dp))  // the page ends close under its last card, as on the site
    }

@Composable
private fun Small(text: String, color: Color? = null) =
    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = color ?: LocalLook.current.muted)

@Composable
private fun Body(text: String) =
    Text(text, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = LocalLook.current.text)

@Composable
fun SwitchRow(label: String, on: Boolean, help: String = "", change: (Boolean) -> Unit) {
    val k = LocalLook.current
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    Row(Modifier.fillMaxWidth().clickable { fm.clearFocus(); change(!on) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
            if (help.isNotEmpty()) Text(help, style = MaterialTheme.typography.bodySmall, color = k.muted)
        }
        Switch(on, change, colors = SwitchDefaults.colors(checkedTrackColor = k.primary, checkedThumbColor = k.onPrimary))
    }
}

private fun nm(o: JSONObject?, key: String = "name") = o?.optJSONObject(key)?.let { it.optString(T.lang).ifEmpty { it.optString("en").ifEmpty { it.optString("he") } } }
    ?: o?.optString(key) ?: ""

// ------------------------------------------------------------ practice: the list and the daily review are in Learn.kt

/** One practice set: every item type the site has, checked on the server. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DrillPage(st: AppState, id: String) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val d = Repo.list("drills").firstOrNull { it.optString("id") == id } ?: run { Centered { Text(T["post.gone"]) }; return }
    val items = d.optJSONArray("items")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
    val ans = remember(id) { mutableStateMapOf<String, Any>() }
    var result by remember(id) { mutableStateOf<JSONObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    PageColumn {
        if (Repo.isAdmin() || Repo.can("curate") || Repo.can("edit_all")) KOutlined({ st.go(Screen.Page("drilledit", id)) }, Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Edit, null); Spacer(Modifier.width(6.dp)); Text(T["s.db.edit"]) }
        // opened by "Assign" on the card of the list: the assigning part comes first, open, instead of under the practice
        val assignFirst = remember(id) { Repo.assignSeed == id }
        if (assignFirst && canAssign()) AssignPanel(st, id)
        // sent back with a note: the note, before trying again
        Repo.list("dreview").filter { it.optString("uid") == Repo.me && it.optString("drill") == id && it.optString("st") == "back" }.maxByOrNull { it.optLong("done") }
            ?.takeIf { !passed(Repo.me, id) }?.let { r -> Panel(tone = k.warnBg) {
                Text(T["s.r22.backBy", "n" to r.optString("by")], style = MaterialTheme.typography.titleSmall, color = k.warn)
                Text(r.optString("note"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text) } }
        d.optString("desc").takeIf { it.isNotEmpty() }?.let { Body(it) }
        // what this is and what to do
        // given to me: something to hand back; otherwise practice for myself
        val givenBy = givenToMe().firstOrNull { g -> g.first.optString("id") == id }?.second?.optString("by")
        val action = T[if (givenBy != null) "dr.submit" else "dr.checkSelf"]
        if (givenBy != null) Panel(tone = k.tonal) {
            Text(T["dr.givenT"], style = MaterialTheme.typography.titleSmall, color = k.onTonal)
            Text(T["dr.givenH", "n" to givenBy, "c" to items.size, "b" to action], style = MaterialTheme.typography.bodyMedium, color = k.onTonal) }
        else Small(T["dr.intro", "n" to items.size, "b" to action])
        items.forEachIndexed { i, it ->
            val iid = it.optString("id"); val t = it.optString("t")
            val waits = result?.optJSONObject("res")?.optString(iid) == "wait"
            val ok = result?.optJSONObject("res")?.let { r -> if (r.has(iid) && !waits) r.optBoolean(iid) else null }
            Panel(tone = when (ok) { true -> k.okBg; false -> k.warnBg; else -> null }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Small("${i + 1} / ${items.size}")
                    Text(it.optString("q"), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text)
                    // how to answer: one choice, several, true or false...
                    T["dr.h.$t"].takeIf { h -> h != "dr.h.$t" }?.let { h -> Text(h, style = MaterialTheme.typography.labelMedium, color = k.primary) }
                    it.optString("body").takeIf { b -> b.isNotEmpty() }?.let { b -> Body(b) }
                    val opts = it.optJSONArray("opts")?.let { a -> (0 until a.length()).map { j -> a.optString(j) } } ?: emptyList()
                    when (t) {
                        // a circle for one answer, a box for several: the signs people know from every form
                        "one" -> opts.forEachIndexed { j, o -> ChoiceRow(o, ans[iid] == j, many = false) { ans[iid] = j } }
                        "many" -> opts.forEachIndexed { j, o ->
                            @Suppress("UNCHECKED_CAST") val cur = (ans[iid] as? List<Int>) ?: emptyList()
                            ChoiceRow(o, j in cur, many = true) { ans[iid] = if (j in cur) cur - j else cur + j } }
                        "tf" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KChip(T["dr.true"], ans[iid] == true) { ans[iid] = true }; KChip(T["dr.false"], ans[iid] == false) { ans[iid] = false } }
                        "text" -> {
                            // a free answer (key points, or checked by a person) gets a big box and says how it is checked
                            val mode = it.optString("mode", "exact")
                            if (mode != "exact") Small(T[if (mode == "points") "s.r22.wPoints" else "s.r22.wReview"])
                            OutlinedTextField((ans[iid] as? String) ?: "", { v -> ans[iid] = v.take(if (mode == "exact") 190 else 2000) }, colors = fieldColors(),
                                minLines = if (mode == "exact") 1 else 5, modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                            if (waits) Small(T["s.r22.waitItem"], k.primary)
                            // outside onboarding it passed at once: the sample answer to compare with
                            if (result?.optJSONArray("self")?.let { a -> (0 until a.length()).any { x -> a.optString(x) == iid } } == true) {
                                val smp = result?.optJSONObject("key")?.optJSONObject(iid)?.optJSONArray("s")?.optString(0).orEmpty()
                                Small(T[if (smp.isNotEmpty()) "s.r22.selfH" else "s.r22.selfNone"], k.ok)
                                if (smp.isNotEmpty()) Body(smp)
                            }
                        }
                        "do", "card" -> {
                            if (t == "card") { var flip by remember { mutableStateOf(false) }
                                KOutlined({ flip = !flip }, Modifier.fillMaxWidth()) { Text(if (flip) it.optString("back") else T["dr.flip"]) } }
                            KChip(if (t == "do") T["dr.done"] else T["dr.knew"], ans[iid] == true) { ans[iid] = !(ans[iid] == true) }
                        }
                        "order" -> {
                            @Suppress("UNCHECKED_CAST") val cur = (ans[iid] as? List<Int>) ?: opts.indices.toList().also { l -> ans[iid] = l }
                            cur.forEachIndexed { pos, oi -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${pos + 1}. " + opts.getOrElse(oi) { "" }, color = k.text, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), modifier = Modifier.weight(1f), textAlign = Side)
                                IconButton({ if (pos > 0) ans[iid] = cur.toMutableList().also { m -> m[pos] = cur[pos - 1]; m[pos - 1] = oi } }) { Icon(Icons.Outlined.ArrowUpward, T["up"], tint = k.muted) }
                                IconButton({ if (pos < cur.size - 1) ans[iid] = cur.toMutableList().also { m -> m[pos] = cur[pos + 1]; m[pos + 1] = oi } }) { Icon(Icons.Outlined.ArrowDownward, T["down"], tint = k.muted) }
                            } }
                        }
                        "match" -> {
                            val left = it.optJSONArray("left")?.let { a -> (0 until a.length()).map { j -> a.optString(j) } } ?: emptyList()
                            val right = it.optJSONArray("right")?.let { a -> (0 until a.length()).map { j -> a.optString(j) } } ?: emptyList()
                            @Suppress("UNCHECKED_CAST") val cur = (ans[iid] as? List<Int>) ?: List(left.size) { -1 }
                            left.forEachIndexed { li, l -> Column {
                                Text(l, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    right.forEachIndexed { ri, r -> KChip(r, cur.getOrNull(li) == ri) { ans[iid] = cur.toMutableList().also { m -> m[li] = ri } } } }
                            } }
                        }
                        "hot" -> {
                            val img = it.optString("img"); val ar = (1f / it.optDouble("ar", 1.0).toFloat()).coerceIn(.1f, 10f)   // the site keeps height / width
                            val spot = ans[iid] as? Pair<*, *>
                            Box(Modifier.fillMaxWidth().aspectRatio(ar).clip(RoundedCornerShape(k.rs)).pointerInput(iid) {
                                detectTapGesturesCompat { o -> ans[iid] = (o.x / size.width) to (o.y / size.height) }
                            }) {
                                Pic(img, Modifier.fillMaxSize(), fill = true)
                                if (spot != null) Box(Modifier.fillMaxSize()) {
                                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                        drawCircle(k.primary, 14.dp.toPx(), Offset((spot.first as Float) * size.width, (spot.second as Float) * size.height), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                                    }
                                }
                            }
                        }
                        "scene" -> {
                            val steps = it.optJSONArray("steps")?.let { a -> (0 until a.length()).mapNotNull { j -> a.optJSONObject(j) } } ?: emptyList()
                            @Suppress("UNCHECKED_CAST") val path = (ans[iid] as? List<Int>) ?: emptyList()
                            var cur: Int? = 0; var lastFb = ""
                            path.forEach { ci -> val c = steps.getOrNull(cur ?: return@forEach)?.optJSONArray("choices")?.optJSONObject(ci)
                                lastFb = c?.optString("fb") ?: ""
                                when (val go = c?.opt("go")) { "end" -> cur = null; "bad" -> {}; is Int -> cur = go; else -> {} } }
                            if (lastFb.isNotEmpty()) Small(lastFb, k.primary)
                            val s = cur?.let { steps.getOrNull(it) }
                            if (s == null) Text(T["dr.sceneEnd"], color = k.ok, style = MaterialTheme.typography.labelLarge)
                            else {
                                Body(s.optString("text"))
                                val ch = s.optJSONArray("choices")
                                for (ci in 0 until (ch?.length() ?: 0)) KOutlined({ ans[iid] = path + ci }, Modifier.fillMaxWidth()) { Text(ch?.optJSONObject(ci)?.optString("c").orEmpty()) }
                            }
                            if (path.isNotEmpty()) TextButton({ ans.remove(iid) }) { Text(T["dr.again"]) }
                        }
                        "info" -> {}
                    }
                }
            }
        }
        result?.let { r ->
            if (r.optBoolean("wait")) Panel(tone = k.tonal) {
                Text(T["s.r22.waitT"], style = MaterialTheme.typography.titleMedium, color = k.onTonal)
                Text(T["s.r22.waitP"], style = MaterialTheme.typography.bodyMedium, color = k.onTonal)
            } else Panel(tone = if (r.optBoolean("pass")) k.okBg else k.warnBg) {
                Text(if (r.optBoolean("pass")) T["dr.pass"] else T["dr.score", "a" to r.optInt("right"), "b" to r.optInt("n")],
                    style = MaterialTheme.typography.titleMedium, color = if (r.optBoolean("pass")) k.ok else k.warn)
            }
        }
        KButton({
            busy = true
            val a = JSONObject()
            ans.forEach { (key, v) -> a.put(key, when (v) {
                is List<*> -> JSONArray(v); is Pair<*, *> -> JSONObject().put("x", (v.first as Float).toDouble()).put("y", (v.second as Float).toDouble()); else -> v }) }
            items.filter { it.optString("t") == "scene" && ans[it.optString("id")] == null }.forEach { a.put(it.optString("id"), JSONArray()) }
            scope.launch {
                val r = st.io { Net.post("/api/drill/$id/check", JSONObject().put("answers", a)) }.getOrNull()
                busy = false
                if (r?.ok == true) { result = r.json; st.sync(); if (givenBy != null) st.snack.showSnackbar(T["dr.sent", "n" to givenBy]) } else st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
            }
        }, Modifier.fillMaxWidth(), enabled = !busy) { Text(action) }
        val answered = items.count { x -> ans.containsKey(x.optString("id")) }
        if (result == null && answered < items.size) Small(T["dr.answered", "a" to answered, "b" to items.size])
        // giving the set to others is an editor's tool: under the practice, not above it
        if (canAssign() && !assignFirst) AssignPanel(st, id)
    }
}

/** One answer of a question: a circle when one answer is right, a box when several can be. */
@Composable
private fun ChoiceRow(text: String, on: Boolean, many: Boolean, click: () -> Unit) {
    val k = LocalLook.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).background(if (on) k.tonal else Color.Transparent).clickable { click() }
        .padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (many) androidx.compose.material3.Checkbox(on, { click() }) else androidx.compose.material3.RadioButton(on, { click() })
        Text(text, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = if (on) k.onTonal else k.text, modifier = Modifier.weight(1f), textAlign = Side)
    }
}

/** Taps on a picture, without the gesture library: down and up close together. */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectTapGesturesCompat(onTap: (Offset) -> Unit) =
    detectTapGestures(onTap = onTap)

/** The questions of an onboarding item: picks are positions as shown, checked on the server. */
@Composable
private fun QuizPage(st: AppState, item: String) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val qs = Repo.D.optJSONObject("quiz")?.optJSONArray(item)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
    val picks = remember(item) { mutableStateListOf<Int>().apply { repeat(qs.size) { add(-1) } } }
    var wrong by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    PageColumn {
        qs.forEachIndexed { i, q ->
            Panel(tone = if (i in wrong) k.warnBg else null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(q.optString(T.lang).ifEmpty { q.optString("en") }, style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text)
                    val o = q.optJSONObject("o")?.let { it.optJSONArray(T.lang) ?: it.optJSONArray("en") }
                    for (j in 0 until (o?.length() ?: 0)) KChip(o!!.optString(j), picks.getOrNull(i) == j) { picks[i] = j }
                }
            }
        }
        if (msg.isNotEmpty()) Text(msg, color = k.warn)
        KButton({
            busy = true
            scope.launch {
                val r = st.io { Net.post("/api/onboard/quiz", JSONObject().put("item", item).put("picks", JSONArray(picks.toList()))) }.getOrNull()
                busy = false
                when {
                    r?.ok == true -> { st.sync(); st.back(); st.snack.showSnackbar(T["quiz.ok"]) }
                    r?.json?.optString("error") == "quiz:wait" -> msg = T["quiz.wait", "m" to r.json.optInt("m")]
                    r?.json?.has("wrong") == true -> { val w = r.json.getJSONArray("wrong"); wrong = (0 until w.length()).map { w.getInt(it) }.toSet()
                        msg = T["quiz.wrong", "n" to wrong.size] }
                    else -> msg = T["err", "e" to (r?.err() ?: T["srv.off"])]
                }
            }
        }, Modifier.fillMaxWidth(), enabled = !busy && picks.none { it < 0 }) { Text(T["dr.check"]) }
    }
}

// ------------------------------------------------------------ my settings

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MinePage(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val autofill = androidx.compose.ui.platform.LocalAutofillManager.current
    val u = Repo.meUser() ?: return
    val n = u.optJSONObject("notif") ?: JSONObject()
    /* shown at once, then saved; a refusal says so (the buttons looked dead before */
    fun sendNotif(nn: JSONObject) {
        Repo.showMine("notif", nn)
        scope.launch {
            val r = st.io { Repo.setMineObj("notif", nn) }.getOrNull()
            st.changed(); if (r?.ok != true) st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
        }
    }
    // from what is shown now, not from the page's first drawing: two quick taps kept only the second one
    fun nowNotif() = JSONObject(((Repo.mineNow("notif") as? JSONObject) ?: JSONObject()).toString())
    fun setNotif(key: String, v: Any) = sendNotif(nowNotif().put(key, v))
    var cur by remember { mutableStateOf("") }; var nw by remember { mutableStateOf("") }; var nw2 by remember { mutableStateOf("") }
    var pwMsg by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    PageColumn {
        Panel {
            PanelTitle(T["notes"], Icons.Outlined.Notifications)
            // the same rows, words and order as "My settings" on the site
            val mine = n.optInt("comment", 1) == 1 && n.optInt("answer", 1) == 1 && n.optInt("accepted", 1) == 1
            SwitchRow(T["mine.mineT"], mine, T["mine.mineH"]) { on ->
                val v = if (on) 1 else 0
                sendNotif(nowNotif().put("comment", v).put("answer", v).put("accepted", v))
            }
            HorizontalDivider(color = k.line)
            SwitchRow(T["s.nt.k.newtag"], n.optInt("newtag", 1) == 1) { setNotif("newtag", if (it) 1 else 0) }
            if (!Repo.isPublic) {
                HorizontalDivider(color = k.line)
                SwitchRow(T["mine.task"], n.optInt("task", 1) == 1, T["mine.taskH"]) { setNotif("task", if (it) 1 else 0) }
            }
            HorizontalDivider(color = k.line)
            Column(Modifier.padding(vertical = 6.dp)) {
                Text(T["mine.mail"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                Small(T["mine.mailH"])
            }
            val cur = n.optString("mail").ifEmpty { "off" }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(listOf("off", "now"), listOf("day", "week")).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { m ->
                            val on = cur == m
                            val shape = RoundedCornerShape(k.rs)
                            Box(Modifier.weight(1f).heightIn(min = 44.dp).clip(shape)
                                .background(if (on) (if (k.inkOn) k.text else k.primary) else k.surface2)
                                .border(1.dp, if (on) Color.Transparent else k.line, shape)
                                .clickable { setNotif("mail", m) }.padding(horizontal = 8.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center) {
                                Text(T["mine.mail.$m"], color = if (on) (if (k.inkOn) k.bg else k.onPrimary) else k.text,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium),
                                    textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
        Panel {
            PanelTitle(T["mine.pw"], Icons.Outlined.Key)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Triple(T["mine.pwCur"], cur) { v: String -> cur = v }, Triple(T["mine.pwNew"], nw) { v: String -> nw = v },
                    Triple(T["mine.pwNew2"], nw2) { v: String -> nw2 = v }).forEachIndexed { i, (l, v, set) ->
                    OutlinedTextField(v, set, colors = fieldColors(), label = { Text(l) }, singleLine = true, modifier = Modifier.fillMaxWidth().fillAs(if (i == 0) androidx.compose.ui.autofill.ContentType.Password else androidx.compose.ui.autofill.ContentType.NewPassword),
                        visualTransformation = PasswordVisualTransformation(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                }
                if (pwMsg.isNotEmpty()) Small(pwMsg, k.warn)
                KButton({
                    if (nw != nw2) { pwMsg = T["mine.pwSame"]; return@KButton }
                    busy = true
                    scope.launch {
                        // the server reads "new" ("password" made every change fail as too short)
                        val r = st.io { Net.post("/api/me/password", JSONObject().put("current", cur).put("new", nw)) }.getOrNull()
                        busy = false
                        if (r?.ok == true) {
                            val saved = nw; cur = ""; nw = ""; nw2 = ""; pwMsg = ""; autofill?.cancel()
                            u.optString("username").takeIf { it.isNotEmpty() }?.let { un -> (st.ui ?: scope).launch { Creds.save(ctx, un, saved) } }
                            st.snack.showSnackbar(T["mine.pwDone"])
                        }
                        else pwMsg = pwWhy(r)
                    }
                }, Modifier.fillMaxWidth(), enabled = !busy, blank = cur.isEmpty() || nw.isEmpty()) { Text(T["mine.pwGo"]) }
            }
        }
        TotpPanel(st)
        SeenPanel(st)
        MeLook(st)
        MyA11yPanel(st)
        MyDataPanel(st)
        HelpPanel(st)
        ConnectPanel()
    }
}

/** Help and contact, as the site's card (public_block.js): who the system admins are, and a message to
 *  them that goes where notifications go (the bell and the phone's notification), through /api/contact/admins. */
@Composable
private fun HelpPanel(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    // all the system admins, as the site's line (a person who is one sees his own name too); the message goes to the others
    val admins = Repo.list("assign").filter { it.optString("role") == "sys_admin" }.distinctBy { it.optString("user") }
        .mapNotNull { a -> Repo.list("users").firstOrNull { it.optString("id") == a.optString("user") && !it.optBoolean("del") && !it.optBoolean("blocked") } }
    var open by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Panel {
        PanelTitle(T["s.ct.title"], Icons.Outlined.SupportAgent)
        Body(T["s.ct.mine"])
        if (admins.isNotEmpty()) {
            Small(T["s.r9.admins", "n" to admins.joinToString(", ") { "\u2068" + Repo.seen(it.optString("display")) + "\u2069" }], k.text)
            if (admins.any { it.optString("id") != Repo.me }) TextButton({ open = true; err = "" }, Modifier.padding(top = 4.dp)) { Icon(Icons.Outlined.SupportAgent, null); Spacer(Modifier.width(6.dp)); Text(T["s.r38.ctGo"]) }
        }
    }
    if (open) AlertDialog(onDismissRequest = { if (!busy) open = false },
        title = { Text(T["s.r38.ctT"]) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(text, { text = it.take(1000); err = "" }, label = { Text(T["s.r38.ctL"]) }, minLines = 4, modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
            Text(T["s.r38.ctH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
            if (err.isNotEmpty()) Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { TextButton({
            if (text.trim().length < 3) { err = T["s.ct.short"]; return@TextButton }
            busy = true
            scope.launch {
                val r = st.io { Net.post("/api/contact/admins", JSONObject().put("text", text.trim())) }.getOrNull()
                busy = false
                if (r?.ok == true) { open = false; text = ""; st.snack.showSnackbar(T["s.r38.ctSent"]) }
                else err = T["s." + (r?.json?.optString("error")?.takeIf { it.isNotEmpty() } ?: "srv.saveFail")].let { if (it.startsWith("s.")) T["srv.off"] else it }
            }
        }, enabled = !busy) { Text(T["s.r38.ctSend"]) } },
        dismissButton = { TextButton({ open = false }, enabled = !busy) { Text(T["s.common.cancel"]) } })
}

/**
 * The authenticator app (a 6-digit code by time from Google Authenticator, Microsoft Authenticator
 * or another app, asked at every sign-in instead of the email. On this phone the key opens the authenticator app at
 * once (an otpauth link, which those apps register); on another phone it is typed. Turning it on or off takes a code.
 */
@Composable
private fun TotpPanel(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var on by remember { mutableStateOf<Boolean?>(null) }
    var secret by remember { mutableStateOf("") }; var uri by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var stopping by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { on = st.io { Net.get("/api/me") }.getOrNull()?.json?.let { if (it.has("totp")) it.optBoolean("totp") else null } }
    val isOn = on ?: return
    fun reset() { stopping = false; secret = ""; uri = ""; code = ""; msg = "" }
    // one card for two-step sign-in, as on the site: the code by
    // email as a switch when the organization leaves it to each person, and the authenticator app under it
    val mailOpt = !Repo.isPublic && Repo.D.optJSONObject("org")?.optString("mfa", "off") == "user"
    var mailOn by remember { mutableStateOf((Repo.meUser()?.optInt("mfa", 0) ?: 0) == 1) }
    Panel {
        PanelTitle(T["mfa.card"], Icons.Outlined.VerifiedUser)
        if (mailOpt) {
            SwitchRow(T["mfa.byMail"], mailOn, T["s.mfa.mineH"]) { v ->
                mailOn = v
                scope.launch {
                    val r = st.io { Repo.setMineInt("mfa", if (v) 1 else 0) }.getOrNull()
                    st.changed(); if (r?.ok != true) { mailOn = !v; st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])]) }
                }
            }
            HorizontalDivider(color = k.line)
        }
        Text(T["totp.title"], style = MaterialTheme.typography.titleSmall, color = k.text)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isOn && !stopping) {
                Small(T["totp.onNow"])
                KButton({ reset(); stopping = true }, Modifier.fillMaxWidth()) { Text(T["totp.stop"]) }
            } else if (!isOn && secret.isEmpty()) {
                Small(T["totp.about"])
                Small(T["totp.lost"])
                KButton({
                    busy = true
                    scope.launch {
                        val r = st.io { Net.post("/api/me/totp/begin") }.getOrNull()
                        busy = false
                        val j = r?.json
                        if (r?.ok == true && j != null) { secret = j.optString("secret"); uri = j.optString("uri") }
                        else st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
                    }
                }, Modifier.fillMaxWidth(), enabled = !busy) { Text(T["totp.start"]) }
            } else {
                if (!stopping) {
                    Small(T["totp.here"])
                    KButton({
                        try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) } catch (e: Exception) { msg = T["totp.noApp"] }
                    }, Modifier.fillMaxWidth()) { Text(T["totp.open"]) }
                    Small(T["totp.key"])
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(secret.chunked(4).joinToString(" "), color = k.text,
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace))
                    }
                    Small(T["totp.enter"])
                } else Small(T["totp.stopP"])
                OutlinedTextField(code, { code = it.filter { c -> c.isDigit() }.take(6) }, colors = fieldColors(), singleLine = true,
                    modifier = Modifier.fillMaxWidth(), label = { Text(T["totp.code"]) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                if (msg.isNotEmpty()) Small(msg, k.warn)
                KButton({
                    busy = true
                    scope.launch {
                        val was = stopping
                        val r = st.io { Net.post(if (was) "/api/me/totp/off" else "/api/me/totp/confirm", JSONObject().put("code", code)) }.getOrNull()
                        busy = false
                        if (r?.ok == true) { reset(); on = !was; st.snack.showSnackbar(T[if (was) "totp.stopped" else "totp.done"]) }
                        else msg = if (r == null) T["srv.off"] else T.words("srv.mfaBad")
                    }
                }, Modifier.fillMaxWidth(), enabled = !busy && code.length == 6) { Text(T[if (stopping) "totp.stop" else "totp.confirm"]) }
                TextButton({ reset() }) { Text(T["cancel"]) }
            }
        }
    }
}

/** This phone's server, and a code another phone scans in the app to connect to the same server in one step. */
@Composable
private fun ConnectPanel() {
    val k = LocalLook.current
    val host = Uri.parse(Net.base).host ?: ""
    val fp = Prefs(KohaiApp.ctx).pin(authority(Uri.parse(Net.base)))
    val link = "kohai://setup?s=" + Uri.encode(Net.base) + (fp?.let { "&fp=" + Uri.encode(it) } ?: "")
    val bmp = remember(link) { qrBitmap(link) }
    Panel {
        PanelTitle(T["con.t"], Icons.Outlined.QrCode2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Small(T["con.server"])
            Text(if (showServerAddress()) Net.base.removePrefix("https://") else Repo.orgName(T.lang),
                style = MaterialTheme.typography.bodyLarge.copy(textDirection = if (showServerAddress()) TextDirection.Ltr else Auto), color = k.text)
            HorizontalDivider(color = k.line)
            Text(T["con.other"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
            Small(T["con.otherH"])
            if (bmp != null) Image(bmp.asImageBitmap(), T["con.other"], Modifier.align(Alignment.CenterHorizontally).size(200.dp)
                .clip(RoundedCornerShape(k.rs)).background(Color.White).padding(8.dp))
        }
    }
}

private fun pwWhy(r: Res?): String {
    val e = r?.json?.optJSONObject("error")?.optString("key") ?: r?.json?.optString("error") ?: ""
    return when {
        r == null -> T["srv.off"]
        e.contains("current", true) || r.code == 403 -> T["mine.pwBadCur"]
        e.contains("length") -> T["mine.pwLen"]
        e.contains("common") -> T["mine.pwCommon"]
        e.contains("simple") -> T["mine.pwSimple"]
        else -> T.words(e)
    }
}

// ------------------------------------------------------------ about

@Composable
private fun AboutPage(st: AppState) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    var credits by remember { mutableStateOf(false) }
    if (credits) AlertDialog(onDismissRequest = { credits = false }, confirmButton = { TextButton({ credits = false }) { Text(T["cr.close"]) } },
        title = { Text(T["cr.t"]) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(T["cr.lead"], style = MaterialTheme.typography.bodyMedium)
            listOf("Jetpack Compose, Material 3, Material Icons" to "Google LLC · Apache 2.0",
                "AndroidX Credentials, WorkManager" to "The Android Open Source Project · Apache 2.0",
                "Conscrypt" to "Google LLC · Apache 2.0", "ZXing Android Embedded" to "ZXing authors, Journey Mobile · Apache 2.0",
                "Kotlin" to "JetBrains · Apache 2.0", "IBM Plex Sans Hebrew" to "IBM Corp. · SIL OFL 1.1",
                "Heebo" to "The Heebo Project Authors · SIL OFL 1.1", "Doto" to "The Doto Project Authors · SIL OFL 1.1").forEach { (n, l) ->
                Column { Text(n, style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Ltr)); Text(l, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr), color = k.muted) } }
            Text(T["cr.marks"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        } })
    fun open(u: String) = ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
    PageColumn {
        // the organization's own "about", first, as on the site (r10: for people in the organization
        val ab = Repo.D.optJSONObject("org")?.optJSONObject("about")
        val orgAbout = (ab?.optString(T.lang)?.takeIf { it.isNotBlank() } ?: ab?.optString("he")?.takeIf { it.isNotBlank() } ?: ab?.optString("en")).orEmpty().trim()
        if (orgAbout.isNotEmpty() && !Repo.isPublic) Panel {
            PanelTitle(T["ab.org", "org" to Repo.orgName(T.lang)], Icons.Outlined.Apartment)
            Text(orgAbout, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content), color = k.text)
        }
        Panel(pad = PaddingValues(18.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painterResource(R.drawable.kohai_mark), "Kohai", Modifier.size(64.dp))
                Text("Kohai", style = MaterialTheme.typography.headlineSmall, color = k.text)
                Text("Kohai today. Senpai tomorrow.", style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr), color = k.primary)
                // the version sits with the app's name, so the page can end on the logo
                Text(T["ab.ver", "v" to "\u2066" + BuildConfig.VERSION_NAME + "\u2069"]  /* an isolate: "1.0" kept in its order */, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = k.muted)
                Spacer(Modifier.height(4.dp))
                if (Repo.isPublic) {
                    // a public network's About is the network's own page, as on the site
                    val name = Repo.orgName(T.lang)
                    if (name.isNotBlank() && name != "Kohai") Text(name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, textDirection = Auto), color = k.text)
                    Body(T["pab2.lead"])
                    Small(T["pab.meta", "u" to Repo.list("users").count { !it.optBoolean("del") }, "p" to Repo.posts().size])
                } else Body(T["about.lead"])
            }
        }
        if (Repo.isPublic) PublicAbout(st)
        else Panel {
            PanelTitle(T["about.why"])
            Body(T["about.whyP"])
        }
        // the site's story, the day in the field, what is inside and how it is built (an organization's About)
        if (!Repo.isPublic) { AboutStory(st); AboutDay(); AboutInside() }
        // what the public network is, moved here from Settings, as the site's About
        if (!Repo.isPublic) Panel {
            PanelTitle(T["s.r22.pn.t"])
            listOf("what", "where", "safe", "why").forEach { Body(T["s.r22.pn.$it"]) }
        }
        Panel {
            PanelTitle(T["vcl.h"])
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Body(T["vcl.p1"]); Body(T["vcl.p2"]); Body(T["vcl.p3"])
                // the projects, as on the site (in the same inset group as the links below
                Text(T["s.vcl.projects"], style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = k.text, modifier = Modifier.padding(top = 10.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs.coerceAtLeast(12.dp))).background(k.surface2)) {
                    @Composable fun Proj(img: Int, name: String, txt: String, url: String) =
                        Row(Modifier.fillMaxWidth().clickable { open(url) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(painterResource(img), null, Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, textDirection = TextDirection.Ltr), color = k.text)
                                Text(txt, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = k.muted)
                            }
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = k.muted, modifier = Modifier.size(18.dp))
                        }
                    Proj(if (k.dark) R.drawable.brand_armonico_dark else R.drawable.brand_armonico, "Armonico", T["s.vcl.arm"], "https://github.com/vestacorelabs/armonico")
                    HorizontalDivider(color = k.line, modifier = Modifier.padding(start = 62.dp))
                    Proj(R.drawable.kohai_mark, "Kohai", T["s.vcl.koh"], "https://github.com/vestacorelabs/kohai")
                }
                // help and contact in the same card: it is all Vesta Core Labs. The account question
                // is a plain line; the two places to go are rows in one inset group, each saying where it leads.
                // the languages, as the site's About lists them
                Row(Modifier.padding(top = 6.dp)) { Text(T["s.ab.langs"], style = MaterialTheme.typography.bodySmall, color = k.muted); Spacer(Modifier.width(10.dp))
                    Text("עברית, English", style = MaterialTheme.typography.bodySmall, color = k.text) }
                Text(T["s.ct.title"], style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = k.text, modifier = Modifier.padding(top = 10.dp))
                Body(T["ct.short"])
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs.coerceAtLeast(12.dp))).background(k.surface2)) {
                    @Composable fun Go(icon: ImageVector, title: String, sub: String, url: String) =
                        Row(Modifier.fillMaxWidth().clickable { open(url) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(k.tonal), contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = k.onTonal, modifier = Modifier.size(20.dp)) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, textDirection = TextDirection.Content), color = k.text)
                                Text(sub, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = k.muted)
                            }
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = k.muted, modifier = Modifier.size(18.dp))
                        }
                    Go(Icons.Outlined.BugReport, T["ab.report"], T["ab.reportH"], "https://github.com/vestacorelabs/kohai/issues")
                    HorizontalDivider(color = k.line, modifier = Modifier.padding(start = 62.dp))
                    Go(Icons.Outlined.Code, T["ab.code"], T["ab.codeH"], "https://github.com/vestacorelabs/kohai")
                    HorizontalDivider(color = k.line, modifier = Modifier.padding(start = 62.dp))
                    // the credits and licenses, as on the site's About
                    Row(Modifier.fillMaxWidth().clickable { credits = true }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, tint = k.primary, modifier = Modifier.padding(horizontal = 16.dp).size(22.dp))
                        Text(T["cr.t"], style = MaterialTheme.typography.bodyLarge, color = k.text)
                    }
                }
                // the logo closes the page: last, at the bottom, nothing after it
                HorizontalDivider(color = k.line, modifier = Modifier.padding(top = 14.dp))
                Image(painterResource(if (k.dark) R.drawable.brand_vcl_dark else R.drawable.brand_vcl_light), "Vesta Core Labs",
                    Modifier.padding(top = 18.dp, bottom = 6.dp).width(200.dp).height(62.dp).align(Alignment.CenterHorizontally), contentScale = ContentScale.Fit)
            }
        }
    }
}

/** The public network's About: a card per subject as an organization's About, in the
 *  site's order (public_block.js): about Kohai, the fields, how the network is used, what is inside, what is written here,
 *  your privacy, who runs the network. No action buttons: the profile and the privacy notice have their own places. */
@Composable
private fun PublicAbout(st: AppState) {
    val k = LocalLook.current
    val posts = Repo.posts()
    @Composable fun Row2(icon: ImageVector, title: String?, text: String) = Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
        Column {
            if (title != null) Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text)
            Text(text, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = if (title != null) k.muted else k.text)
        }
    }
    Panel { PanelTitle(T["pab.kohaiT"]); Body(T["about.whyP"]); Body(T["s.about.one2"]) }
    val fields = Repo.fields()
    if (fields.isNotEmpty()) Panel {
        PanelTitle(T["pab.fieldsT"])
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs.coerceAtLeast(12.dp))).background(k.surface2)) {
            fields.forEachIndexed { i, f ->
                if (i > 0) HorizontalDivider(color = k.line, modifier = Modifier.padding(start = 52.dp))
                val n = posts.count { it.optString("field") == f.optString("id") }
                Row(Modifier.fillMaxWidth().clickable { st.showHome("cat", f.optString("id")) }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(catIcon(f.optString("icon").ifEmpty { f.optString("i") }), null, tint = k.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(Repo.name(f, T.lang), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, textDirection = Auto), color = k.text)
                        Small(when (n) { 0 -> T["pab.n0"]; 1 -> T["pab.n1"]; else -> T["pab.n", "n" to n] })
                    }
                }
            }
        }
    }
    Panel {
        PanelTitle(T["pab2.howT"])
        (1..4).forEach { n ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(k.primary), contentAlignment = Alignment.Center) {
                    Text("$n", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.onPrimary) }
                Spacer(Modifier.width(10.dp))
                Column { Text(T["pab2.h$n"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                    Text(T["pab2.h${n}p"], style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.muted) }
            }
        }
    }
    Panel {
        PanelTitle(T["pab2.inT"])
        listOf(Icons.AutoMirrored.Outlined.MenuBook, Icons.Outlined.Forum, Icons.Outlined.Build, Icons.Outlined.ManageSearch, Icons.Outlined.Notifications,
            Icons.Outlined.Shield, Icons.Outlined.Badge, Icons.Outlined.PhoneAndroid).forEachIndexed { i, ic -> Row2(ic, null, T["pab2.i${i + 1}"]) }
    }
    Panel {
        PanelTitle(T["pab.writeT"])
        listOf("guide", "issue", "question", "file").forEach { x ->
            Column(Modifier.padding(vertical = 4.dp)) { Text(T["s.type.$x"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text); Small(T["pab.$x"]) }
        }
        Body(T["pab.solved"])
        Text(T["pab.notT"], style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text, modifier = Modifier.padding(top = 6.dp))
        Body(T["pab.not"])
    }
    Panel {
        PanelTitle(T["pab2.privT"])
        listOf(Icons.Outlined.Visibility, Icons.Outlined.AdminPanelSettings, Icons.Outlined.Tune, Icons.AutoMirrored.Outlined.Logout)
            .forEachIndexed { i, ic -> Row2(ic, T["pab2.p${i + 1}"], T["pab2.p${i + 1}p"]) }
    }
    Panel {
        PanelTitle(T["pab.runT"])
        Body(T["s.about.b4"])
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(k.rs.coerceAtLeast(10.dp))).background(k.surface2).padding(12.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Shield, null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
            Text(T["pab2.runWarn"], style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.text)
        }
        val admins = Repo.list("assign").filter { it.optString("role") == "sys_admin" }.mapNotNull { a -> Repo.list("users").firstOrNull { it.optString("id") == a.optString("user") && !it.optBoolean("del") && !it.optBoolean("blocked") } }
        if (admins.isNotEmpty()) Small(T["pab.admins"] + ": " + admins.joinToString(", ") { "\u2068" + Repo.seen(it.optString("display")) + "\u2069" }, k.text)
    }
}

// ------------------------------------------------------------ managers: overview, people, units, log

@Composable
private fun Stat(n: String, label: String, m: Modifier) {
    val k = LocalLook.current
    Panel(m, pad = PaddingValues(vertical = 12.dp, horizontal = 6.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(n, style = MaterialTheme.typography.titleLarge.copy(fontFamily = k.numFont), color = k.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = k.muted, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}

/** The searches that found nothing, grouped by meaning when the server has the model, else as they were typed (as on
 *  the site's overview). Each has "write a guide", which opens a new guide with the search as its title. */
@Composable
private fun GapsPanel(st: AppState) {
    val k = LocalLook.current
    var groups by remember { mutableStateOf<List<JSONObject>?>(null) }
    LaunchedEffect(st.version) {
        val r = st.io { Net.get("/api/sem/gaps") }.getOrNull()
        val g = r?.json?.optJSONArray("groups")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
        groups = g.ifEmpty {
            val raw = Repo.D.optJSONArray("misses")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
            raw.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { (q, n) -> JSONObject().put("q", q).put("n", n) }
        }
    }
    val list = groups ?: return
    Panel {
        PanelTitle(T["s.ov.gapsT"], Icons.Outlined.SearchOff)
        if (list.isEmpty()) { Small(T["gaps.none"]); return@Panel }
        list.take(10).forEach { g ->
            val q = g.optString("q")
            val also = g.optJSONArray("all")?.let { a -> (0 until a.length()).map { a.optString(it) } }?.filter { it != q } ?: emptyList()
            val near = g.optJSONArray("near")?.optString(0)?.let { Repo.post(it) }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(q, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text)
                    if (also.isNotEmpty()) Small(T["s.sem.also", "x" to also.take(4).joinToString(" · ")])
                    if (near != null) Text(T["s.sem.near", "x" to near.optString("title")], style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.primary,
                        modifier = Modifier.clickable { st.go(Screen.Post(near.optString("id"))) })
                }
                Text("${g.optInt("n", 1)}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.muted)
                TextButton({ Repo.seed = JSONObject().put("p", JSONObject().put("type", "guide").put("title", q)); st.go(Screen.New) }) { Text(T["s.ov.write"]) }
            }
        }
    }
}

@Composable
private fun OverviewPage(st: AppState) {
    val k = LocalLook.current
    val posts = Repo.posts()
    val users = Repo.list("users").filter { !it.optBoolean("del") }
    val onb = Repo.D.optJSONObject("onboard")
    val openIssues = posts.count { it.optString("type") == "issue" && !it.optBoolean("fixed") }
    val noAnswer = posts.count { it.optString("type") == "question" && Repo.answers(it.optString("id")).isEmpty() }
    val waiting = onb?.keys()?.asSequence()?.sumOf { uid -> onb.optJSONObject(uid)?.let { o -> o.keys().asSequence().count { o.optString(it) == "wait" } } ?: 0 } ?: 0
    PageColumn {
        if (Repo.isAdmin()) ReadyPanels(st)
        OvAttention(st)   // what waits for handling, first, as on the site
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("${users.size}", T["ov.people"], Modifier.weight(1f)); Stat("${posts.size}", T["ov.posts"], Modifier.weight(1f))
            Stat("${onb?.length() ?: 0}", T["ov.onb"], Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("$openIssues", T["ov.issues"], Modifier.weight(1f)); Stat("$noAnswer", T["ov.noAnswer"], Modifier.weight(1f))
            Stat("$waiting", T["ov.wait"], Modifier.weight(1f))
        }
        Panel {
            // the site's "Knowledge by category": its title and its line
            PanelTitle(T["s.r9.catT"], Icons.Outlined.Category)
            Small(T["s.r9.catH"])
            // the most posts first, and the posts with no category as a last row of their own, as the site lists them
            val ids = Repo.cats().map { it.optString("id") }.toSet()
            val none = posts.count { Repo.catOf(it).let { c -> c.isNullOrEmpty() || c !in ids } }
            (Repo.cats().map { c -> c to posts.count { Repo.catOf(it) == c.optString("id") } } + (if (none > 0) listOf(null to none) else emptyList())).sortedByDescending { it.second }.forEach { (c, n) ->
                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (c != null) catIcon(c.optString("icon")) else Icons.AutoMirrored.Outlined.HelpOutline, null, tint = k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                    Text(if (c != null) Repo.name(c, T.lang) else T["s.r9.noCat"], color = k.text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("$n", color = k.primary, style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont)) } }
        }
        // the rest of the site's overview: what saved the most calls, who knows best, the people in onboarding, by unit
        OvTopSaved(st)
        OvExperts()
        OvOnboarding()
        OvByUnit()
        if (Repo.isAdmin() || Repo.can("curate") || Repo.can("edit_all") || Repo.can("manage_users")) GapsPanel(st)  // as on the site and the server (sees_gaps)
        OvReviews(st)
        OvTrash(st)
        Panel {
            PanelTitle(T["side.log"], Icons.Outlined.History) { TextButton({ st.tab("p:log") }) { Text(T["ov.all"]) } }
            logGroups(Repo.list("audit").reversed()).take(6).forEach { (a, n) -> LogLine(a, n) }
        }
    }
}

@Composable
private fun LogLine(a: JSONObject, n: Int = 1) {
    val k = LocalLook.current
    val vars = a.optJSONObject("vars")
    // the same words as the site's log ("Signed in", "Added Dana"), never the event's code
    // a path's key ("unit:u4", "job:x") in words, never the raw key
    val what = Events.text(a.optString("key"), vars, T.rtl).replace(Regex("\\b(unit|job):([A-Za-z0-9._-]+)")) { m -> T["log.pathOf", "x" to (if (m.value.startsWith("job:")) Jobs.name(m.value.substring(4)) else Repo.unitName(m.value.substring(5), T.lang).ifEmpty { m.value.substring(5) })] }
    val x = if (what.isNotEmpty()) "" else vars?.optString("x")?.takeIf { it.isNotEmpty() } ?: vars?.optString("user")?.takeIf { it.isNotEmpty() } ?: ""
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(listOf((if (a.isNull("actor")) "" else a.optString("actor")).ifEmpty { T["log.system"] }, what, x).filter { it.isNotEmpty() }.joinToString(" · ") + if (n > 1) " · " + T["log.times", "n" to "$n"] else "",
            // in the interface's direction: a Latin name at the start turned the whole line around, and the count was drawn glued to the wrong word
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = if (T.rtl) TextDirection.Rtl else TextDirection.Ltr), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
        Small(ago(a.optLong("ts")))
    }
}

private fun logSig(a: JSONObject): String {
    val v = a.optJSONObject("vars")
    val keys = v?.keys()?.asSequence()?.filter { it != "id" && it != "f" }?.sorted()?.toList() ?: emptyList()
    return a.optString("actor") + "|" + a.optString("key") + "|" + keys.joinToString(",") { it + "=" + v!!.opt(it).toString() }
}

/** Back-to-back actions of the same person, the same thing, within 30 minutes: one line with a count, as on the site. */
private fun logGroups(list: List<JSONObject>): List<Pair<JSONObject, Int>> {
    val out = mutableListOf<Pair<JSONObject, Int>>()
    var lastTs = 0L
    // reading a post ("opened", "nread") is not an action in the log, as on the site
    list.filterNot { it.optString("key") == "ev.change" && it.optJSONObject("vars")?.optString("k") in setOf("opened", "nread") }.forEach { a ->
        // one rule with the server and the site: the same person, the same action, the same values apart from the item's id
        val sig = logSig(a)
        val prev = out.lastOrNull()
        val psig = prev?.let { logSig(it.first) }
        // the server already counts a run (n); joining lines here adds their counts, in the same 30 minutes as the
        // server and the site
        val n = a.optInt("n", 1).coerceAtLeast(1)
        if (prev != null && psig == sig && kotlin.math.abs(lastTs - a.optLong("ts")) < 30 * 60_000) out[out.size - 1] = prev.first to prev.second + n
        else out.add(a to n)
        lastTs = a.optLong("ts")
    }
    return out
}

@Composable
private fun LogPage() {
    // the site's log page (app_block.js siteLog): the lead, and every action on a line of its own with its exact time,
    // who, what, and for sign-ins the address it came from. Reading a post is not an action in the log.
    val k = LocalLook.current
    val days = (Repo.D.optJSONObject("org")?.optInt("logDays", 730) ?: 730).coerceAtLeast(1)
    val from = System.currentTimeMillis() - days * 86_400_000L
    val list = Repo.list("audit").filter { it.optLong("ts") >= from }
        .filterNot { it.optString("key") == "ev.change" && it.optJSONObject("vars")?.optString("k") in setOf("opened", "nread") }.reversed()
    val fmt = java.text.SimpleDateFormat("d/M/yyyy H:mm", java.util.Locale.US)
    val withIp = setOf("ev.login", "ev.loginFail", "ev.mfaFail", "ev.mfaSent", "ev.lock", "ev.logout")
    LazyColumn(contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, 60.dp)) {
        item { Small(T["s.r27.logLead"]); Spacer(Modifier.height(6.dp)) }
        if (list.isEmpty()) item { Small(T["log.none"]) }
        items(list.withIndex().toList(), key = { (i, _) -> "l$i" }) { (_, a) ->
            val vars = a.optJSONObject("vars")
            val what = Events.text(a.optString("key"), vars, T.rtl).replace(Regex("\\b(unit|job):([A-Za-z0-9._-]+)")) { m -> T["log.pathOf", "x" to (if (m.value.startsWith("job:")) Jobs.name(m.value.substring(4)) else Repo.unitName(m.value.substring(5), T.lang))] }
            val x = if (what.isNotEmpty()) "" else vars?.optString("x")?.takeIf { it.isNotEmpty() } ?: vars?.optString("user")?.takeIf { it.isNotEmpty() } ?: ""
            val ip = a.optString("ip").takeIf { it.isNotEmpty() && a.optString("key") in withIp }
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row { Text((if (a.isNull("actor")) "" else a.optString("actor")).ifEmpty { T["log.system"] }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text, modifier = Modifier.weight(1f).padding(end = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        textAlign = if (T.rtl) TextAlign.Right else TextAlign.Left)   // a name in the other language still starts at the row's start
                    Text(fmt.format(java.util.Date(a.optLong("ts"))), style = MaterialTheme.typography.bodySmall, color = k.muted) }   // the plain font: in the dotted one the date's points read as commas
                Text(listOf(what, x).filter { it.isNotEmpty() }.joinToString(" · "), style = MaterialTheme.typography.bodyMedium.copy(textDirection = if (T.rtl) TextDirection.Rtl else TextDirection.Ltr), color = k.text, modifier = Modifier.fillMaxWidth())
                if (ip != null) Small(T["s.r27.from", "ip" to "\u2066$ip\u2069"])
                // the phone the action came from, when the organization keeps it (Device.kt): its id, short, and its own address
                val dev = vars?.optString("dev").orEmpty(); val dip = vars?.optString("dip").orEmpty()
                if (dev.isNotEmpty() || dip.isNotEmpty()) Small(listOfNotNull(dev.takeIf { it.isNotEmpty() }?.let { T["log.dev", "d" to "\u2066${it.take(8)}\u2069"] },
                    dip.takeIf { it.isNotEmpty() }?.let { T["log.dip", "ip" to "\u2066$it\u2069"] }).joinToString(" · "))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        }
    }
}

// ------------------------------------------------------------ emails, settings, QR

// as on the site: practice sent has an email; invitation and offboarding are about a public account, so
// they are listed only when this organization works with the public network
private val MAIL_KINDS_ALL = listOf("welcome", "reset", "pwChanged", "mfa", "onbStart", "taskWait", "taskOk", "taskBack", "drillSet", "comment", "answer", "accepted", "digest", "digestDay", "gaps", "invite", "offboard")
private val MAIL_KINDS: List<String> get() {
    val pub = (Repo.D.optJSONObject("org")?.optString("pubUrl")?.isNotBlank() == true) || Repo.list("users").any { it.has("pub") && !it.isNull("pub") && it.optString("pub").isNotEmpty() }
    return MAIL_KINDS_ALL.filter { pub || (it != "invite" && it != "offboard") }
}

/* The site's emails page (overview_block.js: siteEmails, r9SendSample): every email with who gets it and whether it is
   always sent or turned off, the language, a test send of one or of all, the subject and the email itself. */
@Composable
private fun MailsPage(st: AppState) {
    val k = LocalLook.current
    var kind by remember { mutableStateOf("welcome") }
    var lang by remember { mutableStateOf(T.lang) }
    var prev by remember { mutableStateOf<JSONObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val must = setOf("welcome", "reset", "pwChanged", "mfa")
    val off = Repo.D.optJSONObject("org")?.optJSONObject("mailOn")
    LaunchedEffect(kind, lang) { prev = st.io { Net.get("/api/admin/mail/preview?kind=$kind&lang=$lang") }.getOrNull()?.json }
    fun send(all: Boolean) { if (busy) return; busy = true
        scope.launch {
            val r = st.io { Net.post("/api/admin/mail/sample", if (all) JSONObject().put("all", 1) else JSONObject().put("kind", kind)) }.getOrNull(); busy = false
            val j = r?.json
            st.snack.showSnackbar(if (r?.ok == true && j?.optBoolean("ok", true) != false) (if (all) T["s.r9.sentAll", "n" to j?.optInt("n"), "to" to j?.optString("to")] else T["s.r9.sent", "to" to j?.optString("to")])
                else T["s.r9.sendFail", "e" to (j?.optString("why")?.takeIf { it.isNotEmpty() && it != "other" }?.let { T["s.mailerr.$it"] } ?: j?.optString("error")?.takeIf { it.isNotEmpty() }?.let { e -> T["s.$e"].takeIf { it != "s.$e" } ?: e.take(140) } ?: r?.err() ?: T["srv.off"])])
        } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Small(T["s.mail.lead"])
        Panel(pad = PaddingValues(8.dp)) {
            MAIL_KINDS.forEach { m ->
                val on = kind == m
                val state = if (m !in must && off?.optInt(m, 1) == 0) T["s.r9.off"] else if (m in must) T["s.r9.must"] else ""
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).background(if (on) k.tonal else Color.Transparent)
                    .border(1.dp, if (on) k.primary else Color.Transparent, RoundedCornerShape(k.rs)).clickable { kind = m }.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(T["s.mail.n.$m"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal), color = if (on) k.onTonal else k.text)
                    Text(listOf(T["s.mail.w.$m"], state).filter { it.isNotEmpty() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = if (on) k.onTonal else k.muted)
                }
            }
        }
        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                KChip("עברית", lang == "he") { lang = "he" }; KChip("English", lang == "en") { lang = "en" } }
            KButton({ send(false) }, Modifier.fillMaxWidth().padding(top = 8.dp), enabled = !busy) { Icon(Icons.AutoMirrored.Outlined.Send, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.r9.sendMe"]) }
            KOutlined({ send(true) }, Modifier.fillMaxWidth().padding(top = 6.dp), enabled = !busy) { Icon(Icons.Outlined.AllInbox, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.r9.sendAll"]) }
            prev?.let { p ->
                Text(androidx.compose.ui.text.buildAnnotatedString { pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold)); append(T["s.mail.subj"] + ": "); pop(); append(p.optString("sub")) },
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                Box(Modifier.fillMaxWidth().height(520.dp).clip(RoundedCornerShape(k.rs)).border(1.dp, k.line, RoundedCornerShape(k.rs))) {
                    val html = p.optString("html")
                    AndroidView(factory = { c -> android.webkit.WebView(c).apply { settings.javaScriptEnabled = false; settings.allowFileAccess = false; settings.allowContentAccess = false
                        // a finger inside the mail scrolls the mail; when the mail is at its top or its end, the same drag goes on to
                        // scroll the page
                        var lastY = 0f
                        @Suppress("ClickableViewAccessibility") setOnTouchListener { v, e ->
                            when (e.actionMasked) {
                                android.view.MotionEvent.ACTION_DOWN -> { lastY = e.y; v.parent?.requestDisallowInterceptTouchEvent(true) }
                                android.view.MotionEvent.ACTION_MOVE -> { val dy = lastY - e.y; lastY = e.y
                                    if (dy != 0f) v.parent?.requestDisallowInterceptTouchEvent(v.canScrollVertically(if (dy > 0) 1 else -1)) }
                            }
                            false } } },
                        update = { w -> if (w.tag != html) { w.tag = html; w.loadDataWithBaseURL(null, html, "text/html", "utf-8", null) } }, modifier = Modifier.fillMaxSize())
                }
            } ?: Small(T["loading"])
        }
    }
}


@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun OrgSettingsPage(st: AppState, focus: String = "") {
    // "Set it up" from the overview opens the page at its own card, not at the top.
    // The card asks to be brought into view once the page is drawn.
    val a11yAt = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    LaunchedEffect(focus) { if (focus == "a11y") { kotlinx.coroutines.delay(250); a11yAt.bringIntoView() } }
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val org = Repo.D.optJSONObject("org") ?: JSONObject()
    var nameEn by remember { mutableStateOf(org.optJSONObject("name")?.optString("en") ?: "") }
    var nameHe by remember { mutableStateOf(org.optJSONObject("name")?.optString("he") ?: "") }
    var site by remember { mutableStateOf(org.optString("qrBase")) }
    var pubUrl by remember { mutableStateOf(org.optString("pubUrl")) }
    fun save(change: (JSONObject) -> Unit) {
        val o = Repo.changeKey("org", change)
        scope.launch {
            val r = st.io { Repo.saveKey("org", o) }.getOrNull()
            // the server's reasons in words, not as codes
            val code = r?.json?.optJSONArray("errors")?.optString(0) ?: r?.err()
            val why = when {
                code == null -> T["srv.off"]
                code == "org:mfaNoMail" -> T["s.srv.mfaNoMail"]
                code == "org:pwMin" -> T["s.srv.pwMin8"]
                code.startsWith("org:") -> T["s.srv.orgBad"]
                else -> T.words(code)
            }
            st.changed(); st.snack.showSnackbar(if (r?.ok == true) T["set.saved"] else why)
        }
    }
    if (!Repo.isAdmin()) { Centered { Text(T["set.onlyAdmin"], color = k.muted) }; return }
    PageColumn {
        Panel {
            PanelTitle(T["set.org"], Icons.Outlined.Settings)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrgLogoRow(st)
                HorizontalDivider(color = k.line)
                OutlinedTextField(nameEn, { nameEn = it }, colors = fieldColors(), label = { Text(T["set.nameEn"]) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(nameHe, { nameHe = it }, colors = fieldColors(), label = { Text(T["set.nameHe"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto, textAlign = Side))
                KButton({ save { o -> o.put("name", (o.optJSONObject("name") ?: JSONObject()).put("en", nameEn.trim()).put("he", nameHe.trim())) } },
                    Modifier.fillMaxWidth(), enabled = (nameEn + nameHe).isNotBlank()) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["set.save"]) }
                // the default theme belongs to the organization's own card
                // 
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = k.line)
                Text(T["set.theme"], style = MaterialTheme.typography.bodyLarge, color = k.text)
                Small(T["s.set.themeH"])
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LOOKS.forEach { (v, l) -> KChip(l, org.optString("theme", "material") == v) { save { it.put("theme", v) } } } }
            }
        }
        // signing in and what the log keeps, together
        Panel {
            PanelTitle(T["set.signin"], Icons.Outlined.Lock)
            Text(T["set.mfa"], style = MaterialTheme.typography.bodyLarge, color = k.text)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("off", "user", "admins", "all").forEach { v -> KChip(T["set.mfa.$v"], org.optString("mfa", "off") == v) { save { it.put("mfa", v) } } } }
            // a QR to sign in to the app, shown when an account is made; off unless turned on here
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(T["s.lq.set"], style = MaterialTheme.typography.bodyLarge, color = k.text)
                    Small(T["s.lq.setH"])
                }
                androidx.compose.material3.Switch(org.optInt("loginQr") == 1, { on -> save { it.put("loginQr", if (on) 1 else 0) } })
            }
            // what the log keeps about the phone an action came from (on unless turned off here; nobody can turn it off
            // in their own settings)
            listOf("logDev" to "set.logDev", "logDevIp" to "set.logDevIp").forEach { (key, t) ->
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(T[t], style = MaterialTheme.typography.bodyLarge, color = k.text)
                        Small(T["${t}H"])
                    }
                    androidx.compose.material3.Switch(org.optInt(key, 1) == 1, { on -> save { it.put(key, if (on) 1 else 0) } })
                }
            }
        }
        CategoriesPanel(st)
        Box(Modifier.bringIntoViewRequester(a11yAt)) { A11yPanel(st) }
        // both addresses in one card, one save, and
        // the public network's explanation after its field, closed
        Panel {
            PanelTitle(T["set.addr"], Icons.Outlined.Link)
            var why by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(site, { site = it }, colors = fieldColors(), label = { Text(T["set.site"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://kohai.example.org") }, supportingText = { Text(T["set.siteH"]) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                // a public network has no public network to point to: only the site's own address (as the site)
                if (!Repo.isPublic) OutlinedTextField(pubUrl, { pubUrl = it }, colors = fieldColors(), label = { Text(T["set.pub"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://pub.example.org") }, supportingText = { Text(T["s.pn.urlH"]) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                KButton({ save { o -> o.put("qrBase", site.trim()); if (!Repo.isPublic) o.put("pubUrl", pubUrl.trim()) } }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["set.save"]) }
                // "What the public network is" moved to About, as on the site
            }
        }
        // the rest, rarely changed: the site's own sections, in groups so the list reads
        Panel {
            PanelTitle(T["set.more"], Icons.Outlined.Settings)
            Small(T["set.moreH"])
            // a public network: the site's own groups of its network settings ('s psnav), each opening the site at
            // that group, with the network's words, not the organization's list
            // 
            if (Repo.isPublic) {
                listOf("net", "join", "posts", "mails", "care", "server").forEachIndexed { i, g ->
                    if (i > 0) HorizontalDivider(color = k.line)
                    Row(Modifier.fillMaxWidth().clickable { st.go(Screen.Page("site", "pset:$g")) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(T["pset.$g"], style = MaterialTheme.typography.bodyLarge, color = k.text)
                            Text(T["pset.${g}S"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = k.muted, modifier = Modifier.size(18.dp).graphicsLayer(scaleX = -1f))
                    }
                }
                return@Panel
            }
            val groups = listOf(
                "s.r22.g.org" to listOf("r10.aboutT", "r10.jobsT", "own.t", "pk.t", "an.t", "set.s.posts", "side.path", "r10.secT", "set.s.media"),
                "s.r22.g.priv" to listOf("pub.title", "sx.privT", "pv.sec"),
                "s.r22.g.sec" to listOf("sx.secT", "sec.t", "px.t"),
                "s.r22.g.srv" to listOf("srv.mailT", "r9.mailSet", "mdm.t", "srv.siteT", "lic.title"),
                // resetting the whole system: only the primary admin sees it, as on the site
                "s.r22.g.bk" to listOf("set.s.backup", "rs.t") + (if (Repo.isOwner()) listOf("sr.t") else emptyList()))
            // a public network has no yearly check and no log of security incidents in its settings, as on the site
            val gone = if (Repo.isPublic) setOf("an.t", "sec.t") else emptySet()
            val left = SITE_SECTIONS.filter { it !in NATIVE_SECTIONS && it !in gone && it != "sr.t" && groups.none { g -> it in g.second } }
            (groups + listOf("" to left)).filter { g -> g.second.any { it in SITE_SECTIONS && it !in NATIVE_SECTIONS && it !in gone } }.forEach { (title, keys) ->
                if (title.isNotEmpty()) Text(T[title], style = MaterialTheme.typography.labelLarge, color = k.primary, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp))
                keys.filter { it in SITE_SECTIONS && it !in NATIVE_SECTIONS && it !in gone }.forEachIndexed { i, key ->
                    if (i > 0) HorizontalDivider(color = k.line)
                    Row(Modifier.fillMaxWidth().clickable { if (key == "pk.t") st.go(Screen.Page("packs", "")) else st.go(Screen.Page("site", key)) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(T["s.$key"], style = MaterialTheme.typography.bodyLarge, color = k.text, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = k.muted, modifier = Modifier.size(18.dp).graphicsLayer(scaleX = -1f))
                    }
                }
            }
        }
    }
}


/** A QR code with ZXing (already in the app for scanning), level M, black on white. */
fun qrBitmap(text: String): Bitmap? = try {
    val m = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, 720, 720,
        mapOf(com.google.zxing.EncodeHintType.ERROR_CORRECTION to com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M, com.google.zxing.EncodeHintType.MARGIN to 2))
    val px = IntArray(m.width * m.height) { i -> if (m.get(i % m.width, i / m.width)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
    Bitmap.createBitmap(px, m.width, m.height, Bitmap.Config.ARGB_8888)
} catch (e: Exception) { null }
