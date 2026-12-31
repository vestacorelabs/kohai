package labs.vestacore.kohai

import androidx.compose.material.icons.outlined.FactCheck
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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

/*
 * Onboarding, as on the site's Onboarding page: my path by the organization's stages,
 * with every way an item closes (read, questions, practice, a task sent to the mentor with a note and a photo, sign-offs);
 * the people I mentor (approve, send back with a note, mark sign-offs, add a task); the people in onboarding in my units
 * (start, change the mentor, stop); and the path editor (stages, items, questions; the organization's path and the paths
 * by job and by unit). Everything is saved through the same server checks as the site.
 */

// ------------------------------------------------------------ small parts

@Composable
private fun Line(text: String, color: Color? = null, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = color ?: LocalLook.current.muted, modifier = modifier)

@Composable
private fun SecHead(text: String, icon: ImageVector, sub: String = "", count: Int? = null) {
    val k = LocalLook.current
    Column(Modifier.padding(top = 14.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.titleMedium, color = k.text, modifier = Modifier.weight(1f))
            if (count != null) Text("$count", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.muted)
        }
        if (sub.isNotEmpty()) Line(sub, modifier = Modifier.padding(top = 2.dp))
    }
}

/** A small colored label: done in green, waiting in orange, sent back in the primary. */
@Composable
private fun Pill(text: String, icon: ImageVector, tone: String) {
    val k = LocalLook.current
    val (bg, fg) = when (tone) { "ok" -> k.okBg to k.ok; "warn" -> k.warnBg to k.warn; else -> k.tonal to k.onTonal }
    Row(Modifier.clip(RoundedCornerShape(k.rs)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp))
        Text(text, color = fg, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
    }
}

@Composable
private fun Bar(done: Int, total: Int, modifier: Modifier = Modifier) {
    val k = LocalLook.current
    LinearProgressIndicator(progress = { if (total == 0) 0f else done.toFloat() / total }, modifier = modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
        color = if (total > 0 && done == total) k.ok else k.primary, trackColor = k.line)
}

/** A note under an item: what the new hire wrote, or what the mentor asked to fix. */
@Composable
private fun NoteBox(text: String, fb: Boolean) {
    val k = LocalLook.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).background(if (fb) k.warnBg else k.surface2).padding(10.dp)) {
        Icon(if (fb) Icons.AutoMirrored.Outlined.Undo else Icons.Outlined.StickyNote2, null, tint = if (fb) k.warn else k.muted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = if (fb) k.warn else k.text)
    }
}

/** Saw it / did it with help / cleared alone: the three marks of a sign-off, as on the site. */
@Composable
private fun SignSteps(level: String, teach: Boolean = false, onTeach: (() -> Unit)? = null, set: ((String) -> Unit)? = null) {
    val k = LocalLook.current
    val L = listOf("saw", "assist", "done"); val at = L.indexOf(level)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        L.forEachIndexed { i, x ->
            val on = i <= at
            val shape = RoundedCornerShape(k.rs)
            Box(Modifier.weight(1f).heightIn(min = if (set != null) 40.dp else 28.dp).clip(shape)
                .background(if (on) k.tonal else k.surface2).border(1.dp, if (on) k.primary else k.line, shape)
                .then(if (set != null) Modifier.clickable { set(x) } else Modifier).padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center) {
                Text(T["s.sg.$x"], color = if (on) k.onTonal else k.muted, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
        // the fourth step, once the person does it alone: teaching it to others (the server keeps it apart, in "learn")
        if (onTeach != null && level == "done") {
            val shape = RoundedCornerShape(k.rs)
            Box(Modifier.weight(1f).heightIn(min = 40.dp).clip(shape).background(if (teach) k.tonal else k.surface2).border(1.dp, if (teach) k.primary else k.line, shape)
                .clickable(onClick = onTeach).padding(horizontal = 4.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                Text(T["s.lv.m.teach"], color = if (teach) k.onTonal else k.muted, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
    }
}

fun kindOf(it: JSONObject): String = when { it.optInt("ride") == 1 -> "ride"; it.optInt("sign") == 1 -> "sign"; else -> it.optString("kind") }

fun kindIcon(kind: String): ImageVector = when (kind) {
    "read" -> Icons.AutoMirrored.Outlined.MenuBook; "task" -> Icons.Outlined.Handyman; "tool" -> Icons.Outlined.Construction
    "drill" -> Icons.Outlined.Quiz; "sign" -> Icons.Outlined.VerifiedUser; "ride" -> Icons.Outlined.DirectionsCar
    else -> Icons.Outlined.StickyNote2
}

fun itemTitle(it: JSONObject): String {
    it.optString("ref").takeIf { r -> r.isNotEmpty() }?.let { r -> return Repo.post(r)?.optString("title") ?: "?" }
    if (it.optString("kind") == "drill") Repo.list("drills").firstOrNull { d -> d.optString("id") == it.optString("drill") }?.let { d -> return d.optString("title") }
    return it.optString(T.lang).ifEmpty { it.optString("en").ifEmpty { it.optString("he") } }
}

fun stageName(id: String): String {
    val s = Repo.stages().firstOrNull { it.optString("id") == id } ?: return id
    if (s.optString("he").isEmpty() && s.optString("en").isEmpty()) return T["s.path.$id"].takeIf { it != "s.path.$id" } ?: id
    return (if (T.rtl) s.optString("he").ifEmpty { s.optString("en") } else s.optString("en").ifEmpty { s.optString("he") }).ifEmpty { id }
}

fun stageGoal(id: String): String = Repo.stages().firstOrNull { it.optString("id") == id }?.let {
    if (T.rtl) it.optString("goalHe").ifEmpty { it.optString("goalEn") } else it.optString("goalEn").ifEmpty { it.optString("goalHe") } } ?: ""

/** When a stage runs, in the site's words: before the first day, day N, days N to M, day N on. */
fun stageWin(i: Int, list: List<JSONObject> = Repo.stages()): String {
    val s = list.getOrNull(i) ?: return ""; if (!s.has("day")) return ""
    val d = s.optInt("day"); val nx = list.getOrNull(i + 1)
    val e = if (nx != null && nx.has("day") && nx.optInt("day") > d) nx.optInt("day") - 1 else null
    return when {
        d == 0 -> T["s.r22.win.pre"]
        nx == null || e == null -> T["s.r22.win.from", "a" to d]
        e == d -> T["s.r22.win.one", "a" to d]
        else -> T["s.r22.win.range", "a" to d, "b" to e]
    }
}
fun stageWinOf(id: String): String { val l = Repo.stages(); return stageWin(l.indexOfFirst { it.optString("id") == id }, l) }

/** How an item closes, in the site's words. */
private fun howCloses(it: JSONObject): String = when (kindOf(it)) {
    "task", "ride" -> if (it.optInt("photo") == 1) T["s.pf.how.taskPhoto"] else T["s.pf.how.task"]
    "sign" -> T["s.sg.mine"]
    "drill" -> T["s.path.drill"]
    else -> if (Repo.hasQuiz(it.optString("id"))) T[if (kindOf(it) == "tool") "s.pf.how.tool" else "s.pf.how.quiz"]
        else if (kindOf(it) == "read") T["s.pf.how.open"] else T["s.pf.how.note"]
}

private fun progress(uid: String): Pair<Int, Int>? {
    if (Repo.D.optJSONObject("onboard")?.has(uid) != true) return null
    val all = Repo.pathOf(uid)
    return all.count { Repo.stateOf(uid, it.optString("id")) == "done" } to all.size
}

private fun mentorOf(uid: String): JSONObject? = Repo.D.optJSONObject("mentor")?.optString(uid)?.takeIf { it.isNotEmpty() }?.let { Repo.user(it) }

/** People an onboarding can be started for, or who can mentor: in a unit, not blocked or deleted. */
private fun onbPeople(): List<JSONObject> = Repo.list("users").filter { !it.optBoolean("del") && !it.optBoolean("blocked") && (it.optJSONArray("units")?.length() ?: 0) > 0 }
    .sortedBy { it.optString("display") }

fun canBuildPath() = Repo.isAdmin() || Repo.can("edit_all", orgOnly = true)
fun canRunPaths() = Repo.can("manage_users")

// ------------------------------------------------------------ the page

private sealed class Dlg {
    data class Submit(val item: JSONObject) : Dlg()
    data class Back(val uid: String, val item: JSONObject) : Dlg()
    data class AddTask(val uid: String) : Dlg()
    data class Mentor(val uid: String?) : Dlg()
    data class Stop(val uid: String) : Dlg()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingTab(st: AppState) {
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var dlg by remember { mutableStateOf<Dlg?>(null) }
    val me = Repo.me
    val mine = progress(me)
    val items = Repo.myPath()
    val stages = Repo.stages()
    val mentor = mentorOf(me)
    val mentees = Repo.D.optJSONObject("mentor")?.let { m -> m.keys().asSequence().filter { m.optString(it) == me }.mapNotNull { Repo.user(it) }.toList() } ?: emptyList()
    val runs = canRunPaths()
    val builds = canBuildPath() || Repo.units().any { Repo.canIn("edit_all", it.optString("id")) || Repo.canIn("manage_users", it.optString("id")) }
    val orgO = Repo.D.optJSONObject("org") ?: JSONObject()

    fun save(keys: List<String>, ok: String = "", change: (JSONObject) -> Unit) {
        scope.launch {
            val r = st.io { Repo.edit(keys, change) }.getOrNull()
            st.changed()
            if (r?.ok == true) { if (ok.isNotEmpty()) st.snack.showSnackbar(ok) }
            else st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
        }
    }
    fun setState(uid: String, id: String, v: String?, ok: String = "") = save(listOf("onboard"), ok) { p ->
        val ob = p.getJSONObject("onboard"); val m = ob.optJSONObject(uid) ?: JSONObject()
        if (v == null) m.remove(id) else m.put(id, v); ob.put(uid, m)
    }
    fun markDone(it: JSONObject) {
        if (kindOf(it) == "sign") { scope.launch { st.snack.showSnackbar(T["s.sg.mine"]) }; return }
        if (kindOf(it) in setOf("task", "ride")) {
            // a hands-on task always goes to the mentor, as on the site; without one there is nobody to approve it
            if (mentor != null) dlg = Dlg.Submit(it) else scope.launch { st.snack.showSnackbar(T["s.pf.noMentor"]) }
            return
        }
        setState(me, it.optString("id"), "done")
    }

    LazyColumn(contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {  // no "new post" button on this tab, so no room kept for it
        item {
            Column {
                Text(T["s.path.title"], style = MaterialTheme.typography.headlineSmall, color = k.text)
                Line(T["s.path.lead"], modifier = Modifier.padding(top = 2.dp))
            }
        }
        // ---- my path
        if (mine != null && items.isNotEmpty()) {
            val (done, total) = mine
            val waitN = items.count { Repo.stateOf(me, it.optString("id")) == "wait" }
            item {
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.size(64.dp), strokeWidth = 6.dp,
                                color = if (done == total) k.ok else k.primary, trackColor = k.line)
                            Text("${done * 100 / total}%", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.text)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(T["s.path.of", "a" to done, "b" to total], style = MaterialTheme.typography.titleLarge.copy(fontFamily = k.numFont), color = k.text)
                            Line(when { done == total -> T["s.path.allDone"]; waitN > 0 -> T["s.path.waitN", "n" to waitN]; total - done == 1 -> T["path.left1"]; else -> T["s.path.left", "n" to total - done] })
                        }
                    }
                }
            }
            items.firstOrNull { Repo.stateOf(me, it.optString("id")).let { s -> s != "done" && s != "wait" } }?.let { nx ->
                item(key = "next") {
                    Panel(tone = k.tonal) {
                        Text(T["s.path.nextUp"], style = MaterialTheme.typography.labelLarge, color = k.onTonal)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(kindIcon(kindOf(nx)), null, tint = k.onTonal, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp))
                            Text(itemTitle(nx), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.onTonal, modifier = Modifier.weight(1f), textAlign = Side)
                        }
                        Spacer(Modifier.height(10.dp))
                        ItemActions(st, me, nx, mine = true, next = true, onMark = { markDone(nx) }, onState = { v -> setState(me, nx.optString("id"), v) })
                    }
                }
            }
            if (mentor != null) item(key = "mentor") {
                val ctx = LocalContext.current
                Panel {
                    Text(T["s.path.yourMentor"], style = MaterialTheme.typography.labelLarge, color = k.muted)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(mentor.optString("display"), 40.dp); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(mentor.optString("display"), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text)
                            mentor.optString("role").takeIf { it.isNotEmpty() }?.let { Line(it) }
                        }
                        mentor.optString("email").takeIf { it.isNotEmpty() }?.let { m ->
                            IconButton({ try { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$m"))) } catch (_: Exception) {} }) {
                                Icon(Icons.Outlined.Mail, T["s.path.mailMentor", "n" to mentor.optString("display")], tint = k.primary) }
                        }
                    }
                }
            }
            val groups = items.groupBy { it.optString("stage") }
            val order = (stages.map { it.optString("id") } + groups.keys).distinct().filter { groups.containsKey(it) }
            item(key = "learn") { LearnerPanels(st) }
            item(key = "whole") { WholeWay(me, items, stages) }
            order.forEach { sid ->
                val g = groups[sid]!!.distinctBy { it.optString("id") }
                val dn = g.count { Repo.stateOf(me, it.optString("id")) == "done" }
                item(key = "st:$sid") {
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Flag, null, tint = if (dn == g.size) k.ok else k.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text(stageName(sid), style = MaterialTheme.typography.titleMedium, color = k.text, modifier = Modifier.weight(1f))
                            Text("$dn/${g.size}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.muted)
                        }
                        stageWinOf(sid).takeIf { it.isNotEmpty() }?.let { w ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Schedule, null, tint = k.muted, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(5.dp)); Line(w) } }
                        stageGoal(sid).takeIf { it.isNotEmpty() }?.let { Line(it) }
                        Bar(dn, g.size)
                    }
                }
                items(g, key = { "o:" + it.optString("id") }) { it ->
                    ItemRow(st, me, it, mine = true, onMark = { markDone(it) }, onState = { v -> setState(me, it.optString("id"), v) })
                }
            }
        } else if (mentees.isEmpty() && !runs && !builds) item {
            Panel(pad = PaddingValues(22.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.School, null, tint = k.muted, modifier = Modifier.size(34.dp))
                    Text(T["s.path.none"], color = k.text, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    Line(T["s.path.noneH"])
                }
            }
        }

        // ---- the people I mentor
        if (mentees.isNotEmpty()) {
            item(key = "today") { SecHead(T["s.lv.m.title"], Icons.Outlined.FactCheck) }
            item(key = "todayP") { MentorToday(st, mentees) }
            item(key = "mh") { SecHead(T["s.path.mentees"], Icons.Outlined.SupervisorAccount, T["s.path.menteesS"], mentees.size) }
            items(mentees, key = { "m:" + it.optString("id") }) { m ->
                val uid = m.optString("id")
                val p = progress(uid)
                val all = Repo.pathOf(uid)
                val waits = all.filter { Repo.stateOf(uid, it.optString("id")) == "wait" }
                val signs = all.filter { kindOf(it) == "sign" }
                Panel {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PersonRow(m, p)
                        if (p == null) KButton({ save(listOf("onboard"), T["s.onb.started"]) { x -> x.getJSONObject("onboard").put(uid, JSONObject()) } }) {
                            Icon(Icons.Outlined.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text(T["s.path.start"]) }
                        if (waits.isNotEmpty()) Text(T["s.path.toApprove", "n" to waits.size], style = MaterialTheme.typography.labelLarge, color = k.warn)
                        else if (p != null) Line(T["s.path.nothingWait"])
                        waits.forEach { w ->
                            val n = Repo.pnote(uid, w.optString("id"))
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).border(1.dp, k.line, RoundedCornerShape(k.rs)).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(kindIcon(kindOf(w)), null, tint = k.warn, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                                    Text(itemTitle(w), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text)
                                }
                                if (n.optString("sub").isNotEmpty()) NoteBox(n.optString("sub"), fb = false) else Line(T["s.path.noNote"])
                                n.optString("photo").takeIf { it.isNotEmpty() }?.let { Pic(it, Modifier.fillMaxWidth().heightIn(max = 260.dp)) }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    KButton({ save(listOf("onboard"), T["s.path.approved"]) { x -> val ob = x.getJSONObject("onboard"); ob.put(uid, (ob.optJSONObject(uid) ?: JSONObject()).put(w.optString("id"), "done")) } }) {
                                        Icon(Icons.Outlined.Check, null); Spacer(Modifier.width(4.dp)); Text(T["s.path.approve"]) }
                                    KOutlined({ dlg = Dlg.Back(uid, w) }) { Icon(Icons.AutoMirrored.Outlined.Undo, null); Spacer(Modifier.width(4.dp)); Text(T["s.path.return"]) }
                                }
                            }
                        }
                        if (signs.isNotEmpty() && p != null) {
                            Text(T["s.sg.title"], style = MaterialTheme.typography.labelLarge, color = k.muted, modifier = Modifier.padding(top = 4.dp))
                            signs.forEach { s ->
                                val cur = Repo.stateOf(uid, s.optString("id"))
                                Text(itemTitle(s), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
                                val tch = teaches(uid, s.optString("id"))
                                SignSteps(cur, tch, { (st.ui ?: scope).launch { st.learnPost("teach", JSONObject().put("uid", uid).put("item", s.optString("id")).put("on", if (tch) 0 else 1)) } }) { lvl ->
                                    // the same mark again steps one down, as on the site
                                    val next = if (cur == lvl) (if (lvl == "done") "assist" else if (lvl == "assist") "saw" else null) else lvl
                                    setState(uid, s.optString("id"), next)
                                }
                            }
                        }
                        if (p != null) TextButton({ dlg = Dlg.AddTask(uid) }) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.path.addTaskS"]) }
                    }
                }
            }
        }

        // ---- the paths, for whoever builds them (first, as on the site's page)
        if (builds) {
            val keys = buildList {
                if (canBuildPath()) add("")
                Repo.D.optJSONObject("paths")?.keys()?.asSequence()?.sorted()?.forEach { key ->
                    if (key.startsWith("job:") && canBuildPath()) add(key)
                    if (key.startsWith("unit:") && (canBuildPath() || Repo.canIn("edit_all", key.substring(5)) || Repo.canIn("manage_users", key.substring(5)))) add(key)
                }
            }
            item(key = "ph") { SecHead(T["s.pt.title"], Icons.Outlined.Route, T["s.pt.rule"]) }
            item(key = "paths") {
                Panel {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        keys.forEachIndexed { i, key ->
                            if (i > 0) HorizontalDivider(color = k.line)
                            val users = Repo.list("users").count { !it.optBoolean("del") && !it.optBoolean("blocked") && (it.optJSONArray("units")?.length() ?: 0) > 0 && Repo.pathKey(it.optString("id")) == key }
                            Row(Modifier.fillMaxWidth().clickable { st.go(Screen.Page("pathedit", key)) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Route, null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(pathName(key), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text)
                                    Line(T["s.pe.n", "n" to Repo.pathItems(key).size] + " · " + T["s.pt.uses", "n" to users])
                                }
                                Icon(Icons.Outlined.Edit, T["s.pt.open"], tint = k.muted, modifier = Modifier.size(18.dp))
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                            KOutlined({ st.go(Screen.Page("pathnew", "unit")) }) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.pt.addUnit"]) }
                            if (canBuildPath()) KOutlined({ st.go(Screen.Page("pathnew", "job")) }) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.pt.addJob"]) }
                        }
                    }
                }
            }
            // the stages and their days, as the site's card: the lead, each stage with its days, what can be changed, and the button
            if (canBuildPath()) item(key = "stages") {
                Panel {
                    PanelTitle(T["s.r22.b.t"], Icons.Outlined.Timeline)
                    Line(T["s.r22.b.lead"])
                    val l = Repo.stages()
                    l.forEachIndexed { i, x ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stageName(x.optString("id")), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
                            Line(stageWin(i, l)) } }
                    Line(T["s.r22.b.more"], modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
                    // the stages are an organization setting: the server takes them from a system admin only
                    if (Repo.isAdmin()) KOutlined({ st.go(Screen.Page("stages")) }) { Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.r22.b.edit"]) }
                }
            }
        }

        // ---- the people in onboarding in my units
        if (runs) {
            val rows = Repo.list("users").filter { !it.optBoolean("del") && Repo.D.optJSONObject("onboard")?.has(it.optString("id")) == true }
            item(key = "rh") { SecHead(T["s.onb.manage"], Icons.Outlined.ManageAccounts, count = rows.size) }
            item(key = "rows") {
                Panel {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (rows.isEmpty()) Line(T["s.onb.none"])
                        rows.forEachIndexed { i, u ->
                            val uid = u.optString("id")
                            val p = progress(uid)
                            val w = Repo.pathOf(uid).count { Repo.stateOf(uid, it.optString("id")) == "wait" }
                            if (i > 0) HorizontalDivider(color = k.line)
                            PersonRow(u, p, if (w > 0) T["s.path.waitN", "n" to w] else "")
                            val m = mentorOf(uid)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (m != null) { Line(T["s.onb.mentorLbl"]); Spacer(Modifier.width(4.dp)); Avatar(m.optString("display"), 22.dp); Spacer(Modifier.width(4.dp))
                                    Text(m.optString("display"), style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = Side) }
                                else { Pill(T["s.onb.noMentor"], Icons.Outlined.HourglassTop, "warn"); Spacer(Modifier.weight(1f)) }
                                TextButton({ dlg = Dlg.Mentor(uid) }) { Text(T["s.onb.change"]) }
                                TextButton({ dlg = Dlg.Stop(uid) }) { Text(T["s.onb.stopS"], color = k.warn) }
                            }
                        }
                        KButton({ dlg = Dlg.Mentor(null) }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.PersonAdd, null); Spacer(Modifier.width(6.dp)); Text(T["s.onb.new"]) }
                    }
                }
            }
        }
    }

    // ---- the dialogs
    when (val d = dlg) {
        is Dlg.Submit -> SubmitDialog(d.item, mentor, { dlg = null }) { sub, photo ->
            dlg = null
            save(listOf("onboard", "pnotes"), T["s.path.sentMentor"]) { x ->
                val id = d.item.optString("id")
                val ob = x.getJSONObject("onboard"); ob.put(me, (ob.optJSONObject(me) ?: JSONObject()).put(id, "wait"))
                val pn = x.getJSONObject("pnotes"); val mineN = pn.optJSONObject(me) ?: JSONObject()
                mineN.put(id, (mineN.optJSONObject(id) ?: JSONObject()).put("sub", sub).put("photo", photo ?: "").put("fb", "")); pn.put(me, mineN)
            }
        }
        is Dlg.Back -> TextDialog(T["s.path.return"], itemTitle(d.item), T["s.path.fb"], T["s.path.fbPh"], T["s.path.return"], need = T["s.path.fbNeed"], close = { dlg = null }) { fb ->
            dlg = null
            save(listOf("onboard", "pnotes"), T["s.path.returned"]) { x ->
                val id = d.item.optString("id")
                x.getJSONObject("onboard").optJSONObject(d.uid)?.remove(id)
                val pn = x.getJSONObject("pnotes"); val n = pn.optJSONObject(d.uid) ?: JSONObject()
                n.put(id, (n.optJSONObject(id) ?: JSONObject()).put("fb", fb)); pn.put(d.uid, n)
            }
        }
        is Dlg.AddTask -> AddTaskDialog(Repo.user(d.uid)?.optString("display") ?: "", { dlg = null }) { text, stage, kind ->
            dlg = null
            save(listOf("pextra", "onboard"), T["s.path.taskAdded", "n" to (Repo.user(d.uid)?.optString("display") ?: "")]) { x ->
                val pe = x.getJSONObject("pextra"); val l = pe.optJSONArray(d.uid) ?: JSONArray()
                l.put(JSONObject().put("id", Repo.newId("t")).put("stage", stage).put("kind", kind).put("he", text).put("en", text)); pe.put(d.uid, l)
                val ob = x.getJSONObject("onboard"); if (!ob.has(d.uid)) ob.put(d.uid, JSONObject())
            }
        }
        is Dlg.Mentor -> MentorDialog(d.uid, { dlg = null }) { who, m ->
            dlg = null
            val fresh = Repo.D.optJSONObject("onboard")?.has(who) != true
            save(listOf("onboard", "mentor"), T[if (fresh) "s.onb.started" else "saved.ok"].let { if (it == "saved.ok") T["set.saved"] else it }) { x ->
                val ob = x.getJSONObject("onboard"); if (!ob.has(who)) ob.put(who, JSONObject())
                val mm = x.getJSONObject("mentor"); if (m.isEmpty()) mm.remove(who) else mm.put(who, m)
            }
        }
        is Dlg.Stop -> AlertDialog(onDismissRequest = { dlg = null }, containerColor = k.solid,
            text = { Text(T["s.onb.stopQ", "n" to (Repo.user(d.uid)?.optString("display") ?: "")], color = k.text) },
            confirmButton = { TextButton({ dlg = null; save(listOf("onboard", "mentor")) { x -> x.getJSONObject("onboard").remove(d.uid); x.getJSONObject("mentor").remove(d.uid) } }) {
                Text(T["s.onb.stopS"], color = k.warn) } },
            dismissButton = { TextButton({ dlg = null }) { Text(T["cancel"]) } })
        null -> {}
    }
}

fun pathName(key: String): String = when {
    key.isEmpty() -> T["s.pt.org"]
    key.startsWith("job:") -> T["s.pt.job", "x" to Jobs.name(key.substring(4))]
    else -> T["s.pt.unit", "x" to key.removePrefix("unit:").let { Repo.unitName(it, T.lang).ifEmpty { it } }]
}

/** A person with their progress, as in the site's lists. */
@Composable
private fun PersonRow(u: JSONObject, p: Pair<Int, Int>?, extra: String = "") {
    val k = LocalLook.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Avatar(u.optString("display"), 40.dp); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(u.optString("display"), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            u.optString("role").takeIf { it.isNotEmpty() }?.let { Line(it) }
            if (p != null) Bar(p.first, p.second)
            // the site's words: "3 of 8 / 1 waiting for the mentor"
            if (p != null) Line(listOf(T["s.path.of", "a" to p.first, "b" to p.second], extra).filter { it.isNotEmpty() }.joinToString(" / "), if (extra.isNotEmpty()) k.warn else null)
        }
    }
}

/** One item of a path: what it is, how it closes, its notes, and what the new hire can do with it. */
@Composable
private fun ItemRow(st: AppState, uid: String, it: JSONObject, mine: Boolean, onMark: () -> Unit, onState: (String?) -> Unit) {
    val k = LocalLook.current
    val id = it.optString("id"); val kind = kindOf(it); val s = Repo.stateOf(uid, id)
    val n = Repo.pnote(uid, id)
    val done = s == "done" || (kind == "sign" && s == "done")
    Panel(tone = if (done) k.okBg else null, pad = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(k.rs)).background(if (done) k.ok else k.tonal), contentAlignment = Alignment.Center) {
                    Icon(if (done) Icons.Outlined.Check else kindIcon(kind), null, tint = if (done) Color.White else k.onTonal, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val ref = it.optString("ref").takeIf { r -> r.isNotEmpty() }
                    Text(itemTitle(it), style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto, fontWeight = FontWeight.Medium),
                        color = if (ref != null) k.primary else k.text, modifier = if (ref != null) Modifier.clickable { st.go(Screen.Post(ref)) } else Modifier)
                    Line(T["s.path.$kind"] + (it.optString("with").takeIf { w -> w.isNotEmpty() }?.let { w -> " · " + T["s.rd.with", "x" to w] } ?: "") + " · " + howCloses(it))
                }
            }
            when {
                kind == "sign" -> SignSteps(s)
                s == "done" -> Row(verticalAlignment = Alignment.CenterVertically) { Pill(T["s.path.done"], Icons.Outlined.CheckCircle, "ok")
                    n.optString("quiz").takeIf { q -> q.isNotEmpty() }?.let { q -> Spacer(Modifier.width(8.dp)); Line(q) } }
                s == "wait" -> Pill(T["s.path.wait"], Icons.Outlined.HourglassTop, "warn")
                n.optString("fb").isNotEmpty() -> Pill(T["s.path.returned"], Icons.AutoMirrored.Outlined.Undo, "back")
            }
            if (n.optString("sub").isNotEmpty()) NoteBox(n.optString("sub"), fb = false)
            if (n.optString("fb").isNotEmpty() && s != "done") NoteBox(n.optString("fb"), fb = true)
            n.optString("photo").takeIf { p -> p.isNotEmpty() && s != "" }?.let { p -> Pic(p, Modifier.fillMaxWidth().heightIn(max = 220.dp)) }
            if (mine) ItemActions(st, uid, it, mine, false, onMark, onState)
        }
    }
}

/** The buttons of an item: open, questions, practice, send to the mentor, done, or open it again. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemActions(st: AppState, uid: String, it: JSONObject, mine: Boolean, next: Boolean = false, onMark: () -> Unit, onState: (String?) -> Unit) {
    if (!mine) return
    val id = it.optString("id"); val kind = kindOf(it); val s = Repo.stateOf(uid, id)
    val ref = it.optString("ref").takeIf { r -> r.isNotEmpty() }
    val quiz = Repo.hasQuiz(id)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when {
            s == "done" && kind !in setOf("task", "ride", "sign", "drill") ->
                TextButton({ onState(null) }) { Icon(Icons.AutoMirrored.Outlined.Undo, null); Spacer(Modifier.width(4.dp)); Text(T["s.path.undo"]) }
            s == "done" || s == "wait" || kind == "sign" -> {}
            kind == "drill" -> KButton({ st.go(Screen.Page("drill", it.optString("drill"))) }) { Icon(Icons.Outlined.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text(T["s.pt.open"]) }
            // the next item opens as an active guide: a guess, the reading, and the questions after it
            quiz && next && ref != null && Repo.post(ref) != null -> {
                KButton({ st.go(Screen.Page("read", id)) }) { Icon(Icons.AutoMirrored.Outlined.MenuBook, null); Spacer(Modifier.width(4.dp)); Text(T["s.lv.start"]) }
                KOutlined({ st.go(Screen.Page("quiz", id)) }) { Icon(Icons.Outlined.Quiz, null); Spacer(Modifier.width(4.dp)); Text(T["s.pe.quiz"]) }
            }
            quiz -> {
                if (ref != null) KOutlined({ st.go(Screen.Post(ref)) }) { Icon(Icons.AutoMirrored.Outlined.MenuBook, null); Spacer(Modifier.width(4.dp)); Text(T["s.path.openIt"]) }
                KButton({ st.go(Screen.Page("quiz", id)) }) { Icon(Icons.Outlined.Quiz, null); Spacer(Modifier.width(4.dp)); Text(T["s.pe.quiz"]) }
            }
            kind == "read" && ref != null -> KButton({ onMark(); st.go(Screen.Post(ref)) }) { Icon(Icons.AutoMirrored.Outlined.MenuBook, null); Spacer(Modifier.width(4.dp)); Text(T["s.path.openIt"]) }
            kind == "task" || kind == "ride" -> KButton({ onMark() }) { Icon(Icons.AutoMirrored.Outlined.Send, null); Spacer(Modifier.width(4.dp)); Text(T["s.path.submit"]) }
            else -> KButton({ onMark() }) { Icon(Icons.Outlined.Check, null); Spacer(Modifier.width(4.dp)); Text(T["s.path.mark"]) }
        }
    }
}

// ------------------------------------------------------------ dialogs

/** A task to the mentor: what was done (10 characters or more), and a photo when the task asks for one. */
@Composable
private fun SubmitDialog(item: JSONObject, mentor: JSONObject?, close: () -> Unit, send: (String, String?) -> Unit) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val n = Repo.pnote(Repo.me, item.optString("id"))
    var sub by remember { mutableStateOf(n.optString("sub")) }
    var photo by remember { mutableStateOf(n.optString("photo").ifEmpty { null }) }
    var err by remember { mutableStateOf("") }
    val shot = remember { File(File(ctx.cacheDir, "photos").apply { mkdirs() }, "proof.jpg") }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) photo = jpegOf(shot) }
    val askCam = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) try { camera.launch(FileProvider.getUriForFile(ctx, ctx.packageName + ".files", shot)) } catch (_: Exception) {} }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) try { ctx.contentResolver.openInputStream(u)?.use { i -> shot.outputStream().use { o -> i.copyTo(o) } }; photo = jpegOf(shot) } catch (_: Exception) {} }
    val needPhoto = item.optInt("photo") == 1
    AlertDialog(onDismissRequest = close, containerColor = k.solid,
        title = { Text(itemTitle(item), style = MaterialTheme.typography.titleMedium.copy(textDirection = Auto), color = k.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (mentor != null) Line(T["s.path.submitH", "name" to mentor.optString("display")])
                OutlinedTextField(sub, { sub = it.take(1000); err = "" }, colors = fieldColors(), label = { Text(T["s.path.whatDid"]) }, minLines = 3,
                    placeholder = { Text(T["s.path.whatDidPh"]) }, modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                if (needPhoto || photo != null) {
                    Text(T["s.pf.photo"], style = MaterialTheme.typography.labelLarge, color = k.text)
                    photo?.let { Pic(it, Modifier.fillMaxWidth().heightIn(max = 200.dp)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KOutlined({
                            if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED)
                                try { camera.launch(FileProvider.getUriForFile(ctx, ctx.packageName + ".files", shot)) } catch (_: Exception) {}
                            else askCam.launch(android.Manifest.permission.CAMERA)
                        }) { Icon(Icons.Outlined.CameraAlt, null); Spacer(Modifier.width(4.dp)); Text(T["new.photo"]) }
                        KOutlined({ gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Icon(Icons.Outlined.PhotoLibrary, null); Spacer(Modifier.width(4.dp)); Text(T["x.gallery"]) }
                    }
                }
                if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { KButton({
            when {
                sub.trim().length < 10 -> err = T["s.pf.noteShort"]
                needPhoto && photo == null -> err = T["s.pf.photoNeed"]
                else -> send(sub.trim(), photo)
            }
        }) { Text(T["s.path.send"]) } },
        dismissButton = { TextButton(close) { Text(T["cancel"]) } })
}

/** One text, required: sending a task back with what to fix. */
@Composable
private fun TextDialog(title: String, lead: String, label: String, hint: String, go: String, need: String, close: () -> Unit, done: (String) -> Unit) {
    val k = LocalLook.current
    var v by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, containerColor = k.solid,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, color = k.text) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Line(lead)
            OutlinedTextField(v, { v = it.take(500); err = "" }, colors = fieldColors(), label = { Text(label) }, placeholder = { Text(hint) }, minLines = 3,
                isError = err.isNotEmpty(), supportingText = { if (err.isNotEmpty()) Text(err) }, modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
        } },
        confirmButton = { KButton({ if (v.isBlank()) err = need else done(v.trim()) }) { Text(go) } },
        dismissButton = { TextButton(close) { Text(T["cancel"]) } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTaskDialog(name: String, close: () -> Unit, add: (String, String, String) -> Unit) {
    val k = LocalLook.current
    var text by remember { mutableStateOf("") }
    val ids = Repo.stages().map { it.optString("id") }
    var stage by remember { mutableStateOf(if ("week" in ids) "week" else ids.firstOrNull() ?: "day") }
    var kind by remember { mutableStateOf("task") }
    var err by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, containerColor = k.solid,
        title = { Text(T["s.path.addTask", "name" to name], style = MaterialTheme.typography.titleMedium.copy(textDirection = Auto), color = k.text) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(text, { text = it.take(300); err = "" }, colors = fieldColors(), label = { Text(T["s.path.taskT"]) }, isError = err.isNotEmpty(),
                supportingText = { if (err.isNotEmpty()) Text(err) }, modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
            Text(T["s.path.stage"], style = MaterialTheme.typography.labelLarge, color = k.muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { ids.forEach { s -> KChip(stageName(s), stage == s) { stage = s } } }
            Text(T["s.path.kind"], style = MaterialTheme.typography.labelLarge, color = k.muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("task", "read", "tool", "note").forEach { x -> KChip(T["s.path.$x"], kind == x, icon = kindIcon(x)) { kind = x } } }
        } },
        confirmButton = { KButton({ if (text.isBlank()) err = T["s.path.taskNeed"] else add(text.trim(), stage, kind) }) { Text(T["s.path.addTaskS"]) } },
        dismissButton = { TextButton(close) { Text(T["cancel"]) } })
}

/** Starting onboarding (who, and the mentor), or changing the mentor of someone already in it. */
@Composable
private fun MentorDialog(uid: String?, close: () -> Unit, done: (String, String) -> Unit) {
    val k = LocalLook.current
    val people = onbPeople()
    var who by remember { mutableStateOf(uid ?: "") }
    var m by remember { mutableStateOf(uid?.let { Repo.D.optJSONObject("mentor")?.optString(it) } ?: "") }
    var err by remember { mutableStateOf("") }
    val ob = Repo.D.optJSONObject("onboard")
    AlertDialog(onDismissRequest = close, containerColor = k.solid,
        title = { Text(T[if (uid != null) "s.onb.change" else "s.onb.new"], style = MaterialTheme.typography.titleMedium, color = k.text) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Line(T["s.onb.lead"])
            if (uid == null) {
                Text(T["s.onb.who"], style = MaterialTheme.typography.labelLarge, color = k.text, modifier = Modifier.padding(top = 6.dp))
                people.filter { ob?.has(it.optString("id")) != true }.forEach { p -> Choice(p.optString("display"), p.optString("role"), who == p.optString("id")) { who = p.optString("id"); err = "" } }
            }
            Text(T["s.users.mentor"], style = MaterialTheme.typography.labelLarge, color = k.text, modifier = Modifier.padding(top = 6.dp))
            Choice(T["s.users.noMentor"], "", m.isEmpty()) { m = "" }
            people.filter { it.optString("id") != who }.forEach { p -> Choice(p.optString("display"), p.optString("role"), m == p.optString("id")) { m = p.optString("id"); err = "" } }
            Line(T["s.onb.mentorH"])
            if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
        } },
        confirmButton = { KButton({
            when { who.isEmpty() -> err = T["s.onb.needWho"]; m == who -> err = T["s.onb.self"]; else -> done(who, m) }
        }) { Text(T[if (uid != null) "set.save" else "s.onb.start"]) } },
        dismissButton = { TextButton(close) { Text(T["cancel"]) } })
}

@Composable
fun Choice(label: String, sub: String, on: Boolean, pick: () -> Unit) {
    val k = LocalLook.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).clickable { pick() }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(on, pick, colors = RadioButtonDefaults.colors(selectedColor = k.primary))
        Column(Modifier.weight(1f)) {
            // the label is in the person's language, so it runs in that direction even when it starts with a name in
            // the other script ("Vesta Core Labs and the units under it" came out broken,
            // and a long one goes on a second line instead of being cut
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(textDirection = if (T.lang == "he") TextDirection.Rtl else TextDirection.Ltr),
                color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A photo as the site keeps it: up to 800 points on the long side, JPEG. */
fun jpegOf(f: File, max: Int = 800): String? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, o)
    var s = 1; while (maxOf(o.outWidth, o.outHeight) / (s * 2) >= max) s *= 2
    val b0 = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    val r = minOf(1f, max.toFloat() / maxOf(b0.width, b0.height))
    val b = if (r < 1f) Bitmap.createScaledBitmap(b0, (b0.width * r).toInt(), (b0.height * r).toInt(), true) else b0
    val out = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 80, out)
    "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
} catch (e: Exception) { null }

/** The built-in jobs (the site's web/jobs.json, copied into the app) and the organization's own. */
object Jobs {
    private val all: List<JSONObject> by lazy {
        try {
            val a = JSONArray(KohaiApp.ctx.assets.open("jobs.json").bufferedReader().readText())
            (0 until a.length()).flatMap { i -> a.getJSONObject(i).optJSONArray("jobs")?.let { j -> (0 until j.length()).map { j.getJSONObject(it).put("group", a.getJSONObject(i).optString("id")) } } ?: emptyList() }
        } catch (e: Exception) { emptyList() }
    }
    val groups: List<JSONObject> by lazy { try { JSONArray(KohaiApp.ctx.assets.open("jobs.json").bufferedReader().readText()).let { a -> (0 until a.length()).map { a.getJSONObject(it) } } } catch (e: Exception) { emptyList() } }
    fun own(): List<JSONObject> = Repo.D.optJSONObject("org")?.optJSONArray("jobs")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
    fun list(): List<JSONObject> = own() + all
    fun name(id: String): String = list().firstOrNull { it.optString("id") == id }?.let { it.optString(T.lang).ifEmpty { it.optString("en") } } ?: id
}


/** The whole onboarding in one line (as on the site): each stage with when it runs, where I am now, and how it ends. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WholeWay(me: String, items: List<JSONObject>, stages: List<JSONObject>) {
    val k = LocalLook.current
    var nowSet = false
    Panel {
        PanelTitle(T["s.r22.tl.t"], Icons.Outlined.Timeline)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            stages.forEachIndexed { i, s ->
                val sid = s.optString("id"); val its = items.filter { it.optString("stage") == sid }
                val done = its.all { Repo.stateOf(me, it.optString("id")) == "done" }
                val now = !done && !nowSet; if (now) nowSet = true
                WayStep(stageName(sid) + if (done) " ✓" else "", (if (now) T["s.r22.tl.now"] + " · " else "") + stageWin(i, stages), now, done, false)
            }
            WayStep(T["s.r22.tl.end"], T["s.r22.tl.endH"], !nowSet, false, true)
        }
        Spacer(Modifier.height(8.dp))
        Line(T["s.r22.tl.after"] + " " + T["s.r22.tl.set"])
    }
}

@Composable
private fun WayStep(name: String, sub: String, now: Boolean, done: Boolean, end: Boolean) {
    val k = LocalLook.current
    val shape = RoundedCornerShape(k.rs.coerceAtMost(14.dp))
    Column(Modifier.clip(shape).background(if (now) k.tonal else androidx.compose.ui.graphics.Color.Transparent)
        .border(1.dp, if (now) k.tonal else k.line, shape).padding(horizontal = 10.dp, vertical = 6.dp)
        .then(if (done) Modifier.graphicsLayer(alpha = .72f) else Modifier)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (end) { Icon(Icons.Outlined.Flag, null, tint = if (now) k.onTonal else k.text, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)) }
            Text(name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = if (now) k.onTonal else k.text)
        }
        Text(sub, style = MaterialTheme.typography.labelSmall, color = if (now) k.onTonal else k.muted)
    }
}
