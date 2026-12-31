package labs.vestacore.kohai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/*
 * The learning side of onboarding, as on the site (learning_block.js): what the mentor checks today, the learner's review,
 * skills and mistakes worth another look, and the active guide (a guess before reading, the next step guessed on the way,
 * and the questions after it with how sure the person is). Only the server writes "learn"; the screens post one step.
 */

private fun learnOf(uid: String): JSONObject = Repo.D.optJSONObject("learn")?.optJSONObject(uid) ?: JSONObject()
private fun flagsOf(uid: String): List<JSONObject> = learnOf(uid).optJSONArray("flags")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
private fun inLang(o: JSONObject?): String = o?.optString(T.lang)?.ifEmpty { o.optString("en") }.orEmpty()
/** A question by its key, "item:number", in the reader's language. "" when the item has no such question any more. */
private fun questionText(key: String): String = inLang(quizQ(key.substringBefore(":"), key.substringAfter(":").toIntOrNull() ?: -1))
private fun signsOf(uid: String) = Repo.pathOf(uid).filter { kindOf(it) == "sign" }

fun teaches(uid: String, item: String): Boolean = learnOf(uid).optJSONObject("teach")?.has(item) == true
private val LEVELS = listOf("saw", "assist", "done", "teach")
/** How many of the four steps of a skill are marked (the site's lvLevel). */
fun skillLevel(uid: String, item: String): Int = when (Repo.stateOf(uid, item)) { "done" -> if (teaches(uid, item)) 4 else 3; "assist" -> 2; "saw" -> 1; else -> 0 }

/** One mark of the mentor or manager, then the fresh data. */
suspend fun AppState.learnPost(path: String, body: JSONObject) {
    val r = io { Net.post("/api/learn/$path", body).also { if (it.ok) Repo.refresh(true) } }.getOrNull()
    changed()
    if (r?.ok != true) snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
}

@Composable
private fun Txt(text: String, bold: Boolean = false, modifier: Modifier = Modifier) = Text(text, modifier = modifier, color = LocalLook.current.text,
    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal))

/** A line of feedback in its color: right, a mistake, or information. */
@Composable
private fun Say(text: String, icon: ImageVector, tone: String) {
    val k = LocalLook.current
    val (bg, fg) = when (tone) { "ok" -> k.okBg to k.ok; "warn" -> k.warnBg to k.warn; else -> k.tonal to k.onTonal }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(k.rs)).background(bg).padding(10.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
        Text(text, color = fg, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content))
    }
}

@Composable
private fun Dots(n: Int, say: String) {
    val k = LocalLook.current
    Row(Modifier.semantics { contentDescription = say }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0..3) Box(Modifier.size(14.dp).clip(CircleShape).background(if (i < n) k.primary else k.surface2).border(2.dp, if (i <= n) k.primary else k.line, CircleShape))
    }
}

// ------------------------------------------------------------ the learner, on the onboarding page

/** Today's review, my skills, teaching the next one, and the mistakes worth another look. */
@Composable
fun LearnerPanels(st: AppState) {
    val k = LocalLook.current
    val me = Repo.me
    val due = remember(st.version) { dueQuestions() }
    val items = Repo.myPath(); val done = items.count { Repo.stateOf(me, it.optString("id")) == "done" }
    val signs = signsOf(me)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Panel {
            PanelTitle(T["s.lv.review"], Icons.Outlined.Bolt)
            Small2(if (due.isEmpty()) T["s.lv.reviewNone"] else T["s.lv.reviewN", "n" to due.size, "m" to maxOf(1, Math.round(due.size * 0.6).toInt())])
            if (due.isNotEmpty()) KButton({ st.go(Screen.Page("review")) }, Modifier.padding(top = 8.dp)) { Icon(Icons.Outlined.Bolt, null); Spacer(Modifier.width(6.dp)); Text(T["s.lv.reviewGo"]) }
            Why(T["s.lv.whyReview"])
        }
        if (signs.isNotEmpty()) Panel {
            PanelTitle(T["s.lv.skills"], Icons.Outlined.SignalCellularAlt)
            signs.take(4).forEach { s -> val n = skillLevel(me, s.optString("id"))
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Txt(itemTitle(s), modifier = Modifier.weight(1f)); Spacer(Modifier.width(8.dp)); Dots(n, if (n > 0) T["s.lv.l." + LEVELS[n - 1]] else "") } }
            KOutlined({ st.go(Screen.Page("skills")) }, Modifier.padding(top = 6.dp)) { Text(T["s.lv.skillsAll"]) }
        }
        if (items.isNotEmpty() && done >= Math.ceil(items.size * 0.8)) Panel {
            PanelTitle(T["s.lv.teach"], Icons.Outlined.Campaign)
            Small2(T["s.lv.teachLead"])
            KOutlined({ st.go(Screen.Page("teach")) }, Modifier.padding(top = 8.dp)) { Text(T["s.lv.start"]) }
        }
        val flags = flagsOf(me).map { questionText(it.optString("q")) }.filter { it.isNotEmpty() }
        if (flags.isNotEmpty()) Panel {
            PanelTitle(T["s.lv.flags"], Icons.Outlined.PriorityHigh)
            flags.takeLast(3).forEach { Txt(it, modifier = Modifier.padding(vertical = 4.dp)) }
            Small2(T["s.lv.flagMine"], Modifier.padding(top = 4.dp))
        }
    }
}

// ------------------------------------------------------------ the mentor, on the onboarding page

/** What to check today: mistakes made as certain, who is ready for the next stage, what the group misses, and the
 *  checklist before a new person's first day. */
@Composable
fun MentorToday(st: AppState, mentees: List<JSONObject>) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    fun post(path: String, uid: String, b: JSONObject.() -> Unit) { (st.ui ?: scope).launch { st.learnPost(path, JSONObject().put("uid", uid).apply(b)) } }
    val flags = mentees.flatMap { m -> flagsOf(m.optString("id")).filter { questionText(it.optString("q")).isNotEmpty() }.map { m to it } }
    // the last stage each person closed, when the next one is still open
    val ready = mentees.mapNotNull { m -> val uid = m.optString("id")
        if (Repo.D.optJSONObject("onboard")?.has(uid) != true) return@mapNotNull null
        val all = Repo.pathOf(uid); val ids = Repo.stages().map { it.optString("id") }.filter { s -> all.any { it.optString("stage") == s } }
        val open = ids.indexOfFirst { s -> all.any { it.optString("stage") == s && Repo.stateOf(uid, it.optString("id")) != "done" } }
        if (open > 0) m to ids[open - 1] else null }
    val miss = HashMap<String, Int>()
    mentees.forEach { m -> learnOf(m.optString("id")).optJSONObject("q")?.let { q -> q.keys().forEach { key -> val n = q.optJSONObject(key)?.optInt("miss") ?: 0; if (n > 0) miss[key] = (miss[key] ?: 0) + n } } }
    val top = miss.entries.filter { questionText(it.key).isNotEmpty() }.sortedByDescending { it.value }.take(3)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Panel {
            PanelTitle(T["s.lv.m.flags"], Icons.Outlined.PriorityHigh)
            if (flags.isEmpty()) Small2(T["s.lv.m.flagsNone"])
            flags.forEachIndexed { i, (m, f) ->
                if (i > 0) HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 6.dp))
                Txt(m.optString("display"), bold = true)
                Txt(questionText(f.optString("q")))
                Small2(T["s.lv.m.picked", "x" to isolated(inLang(f.optJSONObject("txt")))])
                KOutlined({ post("seen", m.optString("id")) { put("q", f.optString("q")) } }, Modifier.padding(top = 6.dp)) { Icon(Icons.Outlined.Check, null); Spacer(Modifier.width(6.dp)); Text(T["s.lv.m.seen"]) }
            }
        }
        if (ready.isNotEmpty()) Panel {
            PanelTitle(T["s.lv.m.ready"], Icons.Outlined.Flag)
            ready.forEach { (m, s) -> Txt(T["s.lv.m.readyRow", "n" to isolated(m.optString("display")), "s" to isolated(stageName(s))], modifier = Modifier.padding(vertical = 3.dp)) }
        }
        if (top.isNotEmpty()) Panel {
            PanelTitle(T["s.lv.m.miss"], Icons.Outlined.Insights)
            top.forEach { (key, n) -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt(questionText(key), modifier = Modifier.weight(1f)); Spacer(Modifier.width(8.dp))
                Text(T["s.lv.m.missRow", "n" to n], color = k.warn, style = MaterialTheme.typography.labelMedium) } }
        }
        mentees.filter { m -> val uid = m.optString("id"); Repo.pathOf(uid).none { Repo.stateOf(uid, it.optString("id")) == "done" } || Repo.D.optJSONObject("onboard")?.has(uid) != true }.forEach { m ->
            val uid = m.optString("id"); val pr = learnOf(uid).optJSONObject("prep")
            Panel {
                PanelTitle(T["s.lv.m.prep", "n" to isolated(m.optString("display"))], Icons.Outlined.NotificationsActive)
                listOf("access", "equipment", "first", "buddy", "welcome").forEach { key ->
                    val on = pr?.has(key) == true
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).toggleable(on, role = Role.Checkbox) { v -> post("prep", uid) { put("k", key).put("on", if (v) 1 else 0) } }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(on, null, Modifier.padding(10.dp)); Txt(T["s.lv.p.$key"], modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ------------------------------------------------------------ pages of their own

/** My skills: every sign-off item with its four steps, and what comes next. */
@Composable
fun SkillsPage() {
    val k = LocalLook.current
    val me = Repo.me; val signs = signsOf(me)
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Small2(T["s.lv.skillLead"])
        Panel {
            if (signs.isEmpty()) { Small2(T["s.lv.noSkills"]); return@Panel }
            signs.forEachIndexed { i, s ->
                if (i > 0) HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 8.dp))
                Txt(itemTitle(s), bold = true)
                SkillSteps(skillLevel(me, s.optString("id")))
            }
            signs.firstOrNull { skillLevel(me, it.optString("id")) < 4 }?.let { nx ->
                Spacer(Modifier.size(8.dp))
                Say(T["s.lv.skillNext", "x" to isolated(itemTitle(nx)), "l" to T["s.lv.l." + LEVELS[skillLevel(me, nx.optString("id"))]]], Icons.AutoMirrored.Outlined.DirectionsWalk, "info") }
            Why(T["s.lv.whySkill"])
        }
    }
}

@Composable
private fun SkillSteps(n: Int) {
    val k = LocalLook.current
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        LEVELS.forEachIndexed { i, l ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(if (i < n) k.primary else k.surface2).border(2.dp, if (i <= n) k.primary else k.line, CircleShape), contentAlignment = Alignment.Center) {
                    if (i < n) Icon(Icons.Outlined.Check, T["s.path.done"], tint = k.onPrimary, modifier = Modifier.size(16.dp)) }
                Text(T["s.lv.l.$l"], style = MaterialTheme.typography.labelSmall, color = if (i <= n) k.text else k.muted, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Teach the one who comes after you: a new guide, a better step in an existing one, or a short video. */
@Composable
fun TeachPage(st: AppState) {
    val k = LocalLook.current
    fun home() { while (st.stack.size > 1) st.stack.removeAt(st.stack.lastIndex); st.tab("home") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Small2(T["s.lv.teachLead"])
        listOf(Triple("new", Icons.Outlined.EditNote) { st.go(Screen.New) }, Triple("fix", Icons.Outlined.Build) { home() }, Triple("video", Icons.Outlined.Videocam) { st.go(Screen.New) }).forEach { (x, icon, go) ->
            Panel(onClick = go) { Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = k.primary, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Txt(T["s.lv.t.$x"], bold = true); Small2(T["s.lv.t.${x}H"]) } } }
        }
        Why(T["s.lv.whyTeach"])
    }
}

// ------------------------------------------------------------ the active guide

@Composable
private fun Options(opts: List<String>, pick: Int, right: Int, choose: ((Int) -> Unit)?) {
    val k = LocalLook.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { opts.forEachIndexed { j, o ->
        val tone = when { right < 0 -> if (pick == j) k.tonal else null; j == right -> k.okBg; j == pick -> k.warnBg; else -> null }
        Panel(tone = tone, onClick = choose?.let { c -> { c(j) } }, pad = PaddingValues(12.dp)) {
            Text(o, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content), color = if (pick == j && right < 0) k.onTonal else k.text) }
    } }
}

/** A step to guess in the middle of a guide of three steps or more: the real one, and two from other guides in its language. */
private class Guess(val at: Int, val opts: List<String>, val right: Int)
private fun guessFor(p: JSONObject?): Guess? {
    fun steps(x: JSONObject): List<String> = x.optJSONArray("steps")?.let { a -> (0 until a.length()).map { a.optJSONArray(it)?.optString(1).orEmpty() } } ?: emptyList()
    if (p?.optString("type") != "guide") return null
    val mine = steps(p); if (mine.size < 3) return null
    val he = Regex("[\u0590-\u05FF]"); val at = mine.size / 2
    val others = Repo.posts().filter { it.optString("type") == "guide" && it.optString("id") != p.optString("id") }.flatMap { steps(it) }
        .filter { it.length >= 6 && it !in mine && he.containsMatchIn(it) == he.containsMatchIn(mine[0]) }.distinct().shuffled().take(2)
    if (others.size < 2 || mine[at].isEmpty()) return null
    val opts = (others + mine[at]).shuffled()
    return Guess(at, opts, opts.indexOf(mine[at]))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadPage(st: AppState, item: String) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val it0 = Repo.myPath().firstOrNull { it.optString("id") == item }
    val p = it0?.optString("ref")?.takeIf { it.isNotEmpty() }?.let { Repo.post(it) }
    // the questions as they were when the page opened: an answer brings fresh data, and the page must not move under the person
    val qs = remember(item) { Repo.D.optJSONObject("quiz")?.optJSONArray(item)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList() }
    val guess = remember(item) { guessFor(p) }
    var phase by remember(item) { mutableIntStateOf(0) }
    var before by remember(item) { mutableIntStateOf(-1) }
    var guessed by remember(item) { mutableIntStateOf(-1) }
    var at by remember(item) { mutableIntStateOf(0) }
    var pick by remember(item) { mutableIntStateOf(-1) }
    var conf by remember(item) { mutableStateOf("") }
    var res by remember(item) { mutableStateOf<JSONObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    val picks = remember(item) { mutableStateListOf<Int>() }
    var allRight by remember(item) { mutableStateOf(true) }
    var end by remember(item) { mutableStateOf("") }
    if (it0 == null || p == null || qs.isEmpty()) { Column(Modifier.padding(14.dp)) { Small2(T["post.gone"]) }; return }
    fun opts(q: JSONObject): List<String> = q.optJSONObject("o")?.let { o -> o.optJSONArray(T.lang) ?: o.optJSONArray("en") }?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
    val scroll = rememberPageScroll()
    fun top() { scope.launch { scroll.scrollTo(0) } }
    fun next() {
        if (at < qs.size - 1) { at++; pick = -1; conf = ""; res = null; top(); return }
        if (!allRight) { end = "no"; top(); return }
        busy = true
        scope.launch {
            val r = st.io { Net.post("/api/onboard/quiz", JSONObject().put("item", item).put("picks", JSONArray(picks.toList()))).also { if (it.ok) Repo.refresh(true) } }.getOrNull()
            busy = false; st.changed()
            when { r?.ok == true -> { end = "ok"; top() }
                r?.json?.optString("error") == "quiz:wait" -> st.snack.showSnackbar(T["quiz.wait", "m" to r.json.optInt("m")])
                r?.json?.has("wrong") == true -> { end = "no"; top() }
                else -> st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])]) }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(itemTitle(it0), style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content), color = k.text)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (i in 0..2) Box(Modifier.weight(1f).clip(CircleShape).background(if (i == phase) k.primary else k.surface2).border(1.dp, if (i == phase) k.primary else k.line, CircleShape).padding(6.dp), contentAlignment = Alignment.Center) {
            Text(T["s.lv.ph$i"], style = MaterialTheme.typography.labelMedium, color = if (i == phase) k.onPrimary else if (i < phase) k.text else k.muted, textAlign = TextAlign.Center) } }
        when {
            end.isNotEmpty() -> Panel {
                Say(T[if (end == "ok") "s.lv.passed" else "s.lv.notPassed"], if (end == "ok") Icons.Outlined.TaskAlt else Icons.Outlined.Replay, if (end == "ok") "ok" else "info")
                KButton({ st.back() }, Modifier.fillMaxWidth().padding(top = 10.dp)) { Text(T["s.lv.back"]) }
            }
            phase == 0 -> Panel { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Small2(T["s.lv.preLead"])
                Text(inLang(qs[0]), style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content), color = k.text)
                Options(opts(qs[0]), before, -1) { before = it }
                KButton({ phase = 1; top() }, Modifier.fillMaxWidth(), enabled = before >= 0) { Text(T["s.lv.toRead"]) }
                Why(T["s.lv.whyPre"])
            } }
            phase == 1 -> Panel { Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val steps = p.optJSONArray("steps")
                if (p.optString("type") == "guide" && steps != null) {
                    val hide = guess != null && guessed < 0
                    for (i in 0 until steps.length()) {
                        if (hide && i > guess!!.at) break
                        val s = steps.optJSONArray(i) ?: JSONArray(); val ask = hide && i == guess!!.at
                        Row(verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(if (ask) k.surface2 else k.primary), contentAlignment = Alignment.Center) {
                                Text("${i + 1}", color = if (ask) k.muted else k.onPrimary, style = MaterialTheme.typography.labelLarge) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (ask) { Txt(T["s.lv.predQ"], bold = true); Options(guess!!.opts, -1, -1) { guessed = it } }
                                else {
                                    Txt(s.optString(1), bold = true)
                                    if (s.optString(2).isNotEmpty()) Txt(s.optString(2))
                                    if (s.optString(3).isNotEmpty()) Say(s.optString(3), Icons.Outlined.Warning, "warn")
                                    if (guess != null && i == guess.at) (guessed == guess.right).let { ok ->
                                        Say(if (ok) T["s.lv.predOk"] else T["s.lv.predNo"] + " " + s.optString(1), if (ok) Icons.Outlined.Check else Icons.Outlined.Lightbulb, if (ok) "ok" else "info") }
                                }
                            }
                        }
                    }
                } else {
                    Txt(p.optString("body").ifEmpty { p.optString("when") })
                    KOutlined({ st.go(Screen.Post(p.optString("id"))) }) { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null); Spacer(Modifier.width(6.dp)); Text(p.optString("title")) }
                }
                KButton({ phase = 2; top() }, Modifier.fillMaxWidth(), enabled = guess == null || guessed >= 0) { Text(T["s.lv.readDone"]) }
                if (guess != null) Why(T["s.lv.whyPred"])
            } }
            else -> Panel { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val q = qs[at]
                Small2(T["s.lv.postLead", "a" to at + 1, "b" to qs.size])
                Text((if (at == 0) T["s.lv.again"] else "") + inLang(q), style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content), color = k.text)
                Options(opts(q), pick, res?.optInt("right", -1) ?: -1, if (res == null && !busy) ({ pick = it }) else null)
                if (pick >= 0 && res == null) {
                    Text(T["s.lv.conf"], style = MaterialTheme.typography.labelLarge, color = k.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("guess", "sure", "certain").forEach { c -> KChip(T["s.lv.c.$c"], conf == c) { conf = c } } }
                    if (conf == "certain") Small2(T["s.lv.c.certainH"])
                    KButton({
                        busy = true
                        scope.launch {
                            val r = st.io { Net.post("/api/learn/answer", JSONObject().put("item", item).put("i", at).put("pick", pick).put("conf", conf)) }.getOrNull()
                            busy = false
                            if (r?.ok == true && r.json != null) { res = r.json; picks.add(pick); if (!r.json.optBoolean("ok")) allRight = false }
                            else st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
                        }
                    }, Modifier.fillMaxWidth(), enabled = conf.isNotEmpty() && !busy) { Text(T["dr.check"]) }
                }
                res?.let { r ->
                    val ok = r.optBoolean("ok")
                    Say(T[if (ok) (if (conf == "guess") "s.lv.okGuess" else if (conf == "sure") "s.lv.okSure" else "s.lv.ok") else (if (conf == "certain") "s.lv.badSure" else "s.lv.bad")],
                        if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline, if (ok) "ok" else "warn")
                    KButton({ next() }, Modifier.fillMaxWidth(), enabled = !busy) { Text(T[if (at < qs.size - 1) "s.lv.nextQ" else "s.lv.finish"]) }
                }
                Why(T["s.lv.whyConf"])
            } }
        }
    }
}
