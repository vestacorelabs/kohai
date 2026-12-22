package org.vestacorelabs.kohai

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

/*
 * Practice, as on the site's practice page: today's review (questions from finished onboarding items, at spaced times),
 * where I stand by category, the practice sets by category with my result, and the results of the people I mentor or manage.
 */

@Composable
private fun Small2(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = LocalLook.current.muted, modifier = modifier)

private fun mineLearn(): JSONObject = Repo.D.optJSONObject("learn")?.optJSONObject(Repo.me) ?: JSONObject()
private fun quizQ(item: String, i: Int): JSONObject? = Repo.D.optJSONObject("quiz")?.optJSONArray(item)?.optJSONObject(i)
private fun myItem(id: String) = Repo.myPath().firstOrNull { it.optString("id") == id }

/** Up to 5 questions that are due, the lowest boxes first, never the same item twice in a row (as lvDue on the site). */
fun dueQuestions(): List<String> {
    val q = mineLearn().optJSONObject("q") ?: return emptyList()
    val now = System.currentTimeMillis() / 1000.0
    val ids = q.keys().asSequence().filter { key ->
        val (item, i) = key.split(":").let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: -1) }
        q.optJSONObject(key)?.optDouble("due", 0.0)?.let { it <= now } == true && quizQ(item, i) != null && myItem(item) != null
    }.shuffled().sortedBy { q.optJSONObject(it)?.optInt("box") ?: 0 }.toMutableList()
    val out = mutableListOf<String>(); var last: String? = null
    while (ids.isNotEmpty() && out.size < 5) { val x = ids.firstOrNull { it.substringBefore(":") != last } ?: ids[0]; ids.remove(x); out.add(x); last = x.substringBefore(":") }
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnPage(st: AppState) {
    val k = LocalLook.current
    val drills = Repo.list("drills")
    val res = Repo.D.optJSONObject("drillres")
    val mine = res?.optJSONObject(Repo.me)
    val cats = Repo.cats().filter { c -> drills.any { it.optString("cat") == c.optString("id") } }
    var cat by remember { mutableStateOf("") }
    val due = remember(st.version) { dueQuestions() }
    // where I stand: answers by the category of the guide each question came from
    val by = linkedMapOf<String, Pair<Int, Int>>()
    mineLearn().optJSONObject("q")?.let { q -> q.keys().forEach { key ->
        val r = q.optJSONObject(key) ?: return@forEach; val n = r.optInt("n"); if (n == 0) return@forEach
        val it = myItem(key.substringBefore(":"))
        val c = it?.optString("ref")?.takeIf { x -> x.isNotEmpty() }?.let { ref -> Repo.post(ref) }?.let { p -> Repo.cats().firstOrNull { c -> c.optString("id") == Repo.catOf(p) } }
        val name = c?.let { Repo.name(it, T.lang) } ?: T["s.lv.other"]
        val cur = by[name] ?: (0 to 0); by[name] = (cur.first + n) to (cur.second + r.optInt("miss"))
    } }
    // the people I mentor or manage: their latest results
    val team = res?.keys()?.asSequence()?.filter { it != Repo.me }?.flatMap { uid ->
        val u = Repo.user(uid); val m = res.optJSONObject(uid)
        if (u == null || m == null) emptySequence() else m.keys().asSequence().mapNotNull { did -> drills.firstOrNull { it.optString("id") == did }?.let { d -> Triple(u, d, m.optJSONObject(did) ?: JSONObject()) } }
    }?.sortedByDescending { it.third.optLong("at") }?.take(40)?.toList() ?: emptyList()
    val list = drills.filter { cat.isEmpty() || it.optString("cat") == cat }.sortedByDescending { it.optLong("upd", it.optLong("at")) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Small2(T["s.dr.lead"]) }
        item { GivenToMe(st) }
        item { ReviewQueue(st) }
        if (Repo.isAdmin() || Repo.can("curate") || Repo.can("edit_all")) item {
            KOutlined({ st.go(Screen.Page("drilledit", "")) }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Quiz, null); Spacer(Modifier.width(6.dp)); Text(T["s.dr.new"]) } }
        if (due.isNotEmpty()) item {
            Panel(tone = k.tonal) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Bolt, null, tint = k.onTonal); Spacer(Modifier.width(8.dp))
                    Text(T["s.lv.review"], style = MaterialTheme.typography.titleMedium, color = k.onTonal)
                }
                Spacer(Modifier.height(4.dp))
                Text(T["s.lv.reviewN", "n" to due.size, "m" to maxOf(1, Math.round(due.size * 0.6).toInt())], style = MaterialTheme.typography.bodyMedium, color = k.onTonal)
                Spacer(Modifier.height(10.dp))
                KButton({ st.go(Screen.Page("review")) }) { Icon(Icons.Outlined.Bolt, null); Spacer(Modifier.width(6.dp)); Text(T["s.lv.reviewGo"]) }
            }
        }
        if (by.isNotEmpty()) item {
            Panel {
                PanelTitle(T["s.lv.dom"], Icons.Outlined.Insights)
                Small2(T["s.lv.domLead"])
                by.forEach { (name, v) ->
                    val p = ((v.first - v.second) * 100 / v.first)
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(name, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content, fontWeight = FontWeight.Medium), color = k.text)
                        LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), color = k.primary, trackColor = k.line)
                        Small2(T["s.lv.domRight", "p" to p, "n" to v.first])
                    }
                }
            }
        }
        if (cats.size > 1) item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                KChip(T["s.dr.catAll"], cat.isEmpty(), icon = Icons.Rounded.GridView) { cat = "" }
                cats.forEach { c -> KChip(Repo.name(c, T.lang), cat == c.optString("id"), icon = catIcon(c.optString("icon"))) { cat = c.optString("id") } }
            }
        }
        if (list.isEmpty()) item {
            Panel(pad = PaddingValues(22.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Quiz, null, tint = k.muted, modifier = Modifier.size(34.dp))
                    Text(T["s.dr.empty"], style = MaterialTheme.typography.titleSmall, color = k.text)
                    Small2(T["s.dr.emptyM"])
                }
            }
        }
        items(list, key = { "d:" + it.optString("id") }) { d ->
            val r = mine?.optJSONObject(d.optString("id"))
            val c = Repo.cats().firstOrNull { it.optString("id") == d.optString("cat") }
            Panel(onClick = { st.go(Screen.Page("drill", d.optString("id"))) }) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Quiz, null, tint = k.primary, modifier = Modifier.size(18.dp))
                        Text(T["s.dr.k.${d.optString("kind")}"], style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = k.primary)
                        if (c != null) { Icon(catIcon(c.optString("icon")), null, tint = k.muted, modifier = Modifier.size(15.dp))
                            Text(Repo.name(c, T.lang), style = MaterialTheme.typography.labelMedium, color = k.muted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    Text(d.optString("title"), style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content), color = k.text)
                    d.optString("desc").takeIf { it.isNotEmpty() }?.let { Small2(if (it.length > 140) it.take(140) + "…" else it) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val n = d.optJSONArray("items")?.length() ?: 0
                        Small2(if (n == 1) T["s.dr.items1"] else T["s.dr.items", "n" to n], Modifier.weight(1f))
                        when {
                            r?.optBoolean("pass") == true || r?.optInt("pass") == 1 -> { Icon(Icons.Outlined.CheckCircle, null, tint = k.ok, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                                Text(T["s.dr.passed"], color = k.ok, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)) }
                            r != null -> Small2(T["s.dr.best", "x" to r.optString("best")])
                            else -> Small2(T["s.dr.notYet"])
                        }
                    }
                    // "Edit" and "Assign" on the card itself, as on the site's list, for whoever builds or gives practice
                    val builds = Repo.isAdmin() || Repo.can("curate") || Repo.can("edit_all"); val gives = canAssign()
                    if (builds || gives) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (builds) KOutlined({ st.go(Screen.Page("drilledit", d.optString("id"))) }) { Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.dr.edit"]) }
                        if (gives) KOutlined({ Repo.assignSeed = d.optString("id"); st.go(Screen.Page("drill", d.optString("id"))) }) { Icon(Icons.Outlined.Assignment, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.r22.as"]) }
                    }
                }
            }
        }
        if (team.isNotEmpty()) item {
            Panel {
                PanelTitle(T["s.dr.team"], Icons.Outlined.Groups)
                Small2(T["s.dr.teamH"])
                team.forEach { (u, d, r) ->
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(u.optString("display"), 28.dp); Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(u.optString("display"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Small2(d.optString("title"))
                        }
                        if (r.optBoolean("pass") || r.optInt("pass") == 1) Icon(Icons.Outlined.CheckCircle, T["s.dr.passed"], tint = k.ok, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(r.optString("best").ifEmpty { r.optString("last") }, style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.muted)
                    }
                }
            }
        }
    }
}

/** Today's review: one question at a time, how sure I am, then whether it was right and when it comes back. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewPage(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val ids = remember { dueQuestions() }
    var at by remember { mutableStateOf(0) }
    var pick by remember { mutableStateOf(-1) }
    var conf by remember { mutableStateOf("") }
    var res by remember { mutableStateOf<JSONObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    val out = remember { mutableStateListOf<JSONObject>() }
    fun whenBack(due: Double): String { val d = Math.round((due - System.currentTimeMillis() / 1000.0) / 86400).toInt()
        return T["s.lv.in", "x" to if (d <= 1) T["s.lv.tomorrow"] else T["s.lv.inDays", "n" to d]] }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (ids.isEmpty()) { Small2(T["s.lv.reviewNone"]); return@Column }
        if (at >= ids.size) {
            Small2(T["s.lv.revDone"])
            Panel {
                PanelTitle(T["s.lv.sum"], Icons.Outlined.TaskAlt)
                ids.forEachIndexed { n, key ->
                    val q = quizQ(key.substringBefore(":"), key.substringAfter(":").toInt()); val j = out.getOrNull(n) ?: JSONObject()
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                        Icon(if (j.optBoolean("ok")) Icons.Outlined.CheckCircle else Icons.Outlined.Cancel, null, tint = if (j.optBoolean("ok")) k.ok else k.warn, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(q?.optString(T.lang)?.ifEmpty { q.optString("en") } ?: "", style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.text)
                            myItem(key.substringBefore(":"))?.let { Small2(itemTitle(it)) }
                            if (j.has("due")) Small2(whenBack(j.optDouble("due")))
                        }
                    }
                }
                Why(T["s.lv.whyReview"])
            }
            return@Column
        }
        val key = ids[at]; val item = key.substringBefore(":"); val qi = key.substringAfter(":").toInt()
        val q = quizQ(item, qi) ?: JSONObject()
        val opts = q.optJSONObject("o")?.let { it.optJSONArray(T.lang) ?: it.optJSONArray("en") }
        Small2(T["s.lv.revLead"])
        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { ids.indices.forEach { n ->
                    Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (n <= at) k.primary else k.line)) } }
                myItem(item)?.let { Small2(itemTitle(it)) }
                Text(q.optString(T.lang).ifEmpty { q.optString("en") }, style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content), color = k.text)
                for (j in 0 until (opts?.length() ?: 0)) {
                    val right = res?.optInt("right", -1) ?: -1
                    val tone = when { res == null -> null; j == right -> k.okBg; j == pick -> k.warnBg; else -> null }
                    Panel(tone = tone ?: if (pick == j) k.tonal else null, onClick = if (res == null) ({ pick = j }) else null, pad = PaddingValues(12.dp)) {
                        Text(opts!!.optString(j), style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content), color = if (pick == j && res == null) k.onTonal else k.text)
                    }
                }
                if (pick >= 0 && res == null) {
                    Text(T["s.lv.conf"], style = MaterialTheme.typography.labelLarge, color = k.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("guess", "sure", "certain").forEach { c -> KChip(T["s.lv.c.$c"], conf == c) { conf = c } } }
                    if (conf == "certain") Small2(T["s.lv.c.certainH"])
                    KButton({
                        busy = true
                        scope.launch {
                            val r = st.io { Net.post("/api/learn/answer", JSONObject().put("item", item).put("i", qi).put("pick", pick).put("conf", conf)) }.getOrNull()
                            busy = false
                            if (r?.ok == true && r.json != null) { res = r.json; out.add(r.json) } else st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
                        }
                    }, Modifier.fillMaxWidth(), enabled = conf.isNotEmpty() && !busy) { Text(T["dr.check"]) }
                }
                res?.let { r ->
                    val ok = r.optBoolean("ok")
                    val fb = if (ok) (if (conf == "guess") "s.lv.okGuess" else if (conf == "sure") "s.lv.okSure" else "s.lv.ok") else (if (conf == "certain") "s.lv.badSure" else "s.lv.bad")
                    Text(T[fb], color = if (ok) k.ok else k.warn, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                    KButton({ at++; pick = -1; conf = ""; res = null; if (at >= ids.size) scope.launch { st.sync() } }, Modifier.fillMaxWidth()) {
                        Text(if (at < ids.size - 1) T["s.lv.nextQ"] else T["s.lv.sum"]) }
                }
                Why(T["s.lv.whyMix"])
            }
        }
    }
}

@Composable
private fun Why(text: String) {
    val k = LocalLook.current
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Outlined.Science, null, tint = k.primary, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
        Small2(text)
    }
}

