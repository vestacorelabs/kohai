package org.vestacorelabs.kohai

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/*
 * The practice set builder, as on the site (practice_block.js and act_block.js): the kind, the field, the name, and the items of
 * every type the site has. The server checks the set and keeps the right answers; the app only sends what was written.
 */

private class Choice(c: String = "", fb: String = "", go: Any = "bad") {
    var c by mutableStateOf(c); var fb by mutableStateOf(fb); var go by mutableStateOf(go)   // "end", "bad" or the step it leads to
}

private class Step(text: String = "") {
    var text by mutableStateOf(text)
    val choices = mutableStateListOf<Choice>()
}

private class Item(t: String, val id: String? = null) {
    var t by mutableStateOf(t)
    var q by mutableStateOf(""); var body by mutableStateOf("")
    var opts by mutableStateOf("")                       // one per line
    var one by mutableStateOf<Int?>(null)
    var many by mutableStateOf(setOf<Int>())
    var tf by mutableStateOf(true)
    var accepted by mutableStateOf("")                   // written answers, one per line (or sample answers for a person)
    var mode by mutableStateOf("exact")                  // exact, points or review
    var points by mutableStateOf(""); var need by mutableStateOf(0)
    val wrong = mutableStateListOf<Pair<String, Int>>()  // answers the checker refused lately
    val pairs = mutableStateListOf<Array<String>>()
    var img by mutableStateOf<String?>(null); var ar by mutableStateOf(1f)
    val spots = mutableStateListOf<Triple<Float, Float, Float>>()
    var sz by mutableStateOf("m")
    val steps = mutableStateListOf<Step>()
    var back by mutableStateOf("")
}

private val TYPES = listOf("one", "many", "tf", "order", "text", "do", "match", "hot", "scene", "card", "info")

/** Each kind has its own building blocks and its own first item, as on the site:
 *  a test is questions; a walk-through is explanations with questions between them; a hands-on task is
 *  things to do, with an explanation where needed and a written report. */
private val KIND_TYPES = mapOf(
    "quiz" to listOf("one", "many", "tf", "order", "match", "hot", "text"),
    "walk" to listOf("info", "card", "scene", "one", "tf", "many", "order", "match", "hot", "text"),
    "task" to listOf("do", "info", "text"))
private fun kindStart(kind: String): List<String> = when (kind) { "walk" -> listOf("info", "one"); "task" -> listOf("do"); else -> listOf("one") }
private fun Item.empty() = q.isBlank() && body.isBlank() && opts.isBlank() && img == null && pairs.isEmpty() && steps.isEmpty()
private val SPOT = mapOf("s" to .05f, "m" to .08f, "l" to .12f)

private fun dItemIcon(t: String): ImageVector = when (t) {
    "one" -> Icons.Outlined.RadioButtonChecked; "many" -> Icons.Outlined.CheckBox; "tf" -> Icons.AutoMirrored.Outlined.Rule
    "order" -> Icons.Outlined.FormatListNumbered; "text" -> Icons.Outlined.EditNote; "do" -> Icons.Outlined.Handyman
    "match" -> Icons.Outlined.SyncAlt; "hot" -> Icons.Outlined.MyLocation; "scene" -> Icons.Outlined.AccountTree
    "card" -> Icons.Outlined.Style; else -> Icons.AutoMirrored.Outlined.Notes
}

private fun dKindIcon(kind: String): ImageVector = when (kind) { "walk" -> Icons.Outlined.School; "task" -> Icons.Outlined.Handyman; else -> Icons.Outlined.Quiz }

private fun dLines(s: String) = s.lines().map { it.trim() }.filter { it.isNotEmpty() }

private fun fresh(t: String) = Item(t).apply {
    if (t == "match") { pairs.add(arrayOf("", "")); pairs.add(arrayOf("", "")) }
    if (t == "scene") steps.add(Step().apply { choices.add(Choice(go = "end")); choices.add(Choice(go = "bad")) })
}

/** An item as the server gave it for editing, with its right answers. */
private fun read(o: JSONObject): Item = Item(o.optString("t"), o.optString("id").ifEmpty { null }).apply {
    fun arr(k: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).map { i -> a.opt(i) } } ?: emptyList()
    q = o.optString("q"); body = o.optString("body")
    opts = arr("opts").joinToString("\n") { it.toString() }
    when (t) {
        "one" -> one = (o.opt("key") as? Int)
        "many" -> many = arr("key").filterIsInstance<Int>().toSet()
        "tf" -> tf = o.optBoolean("key", true)
        "text" -> { accepted = arr("key").joinToString("\n") { it.toString() }
            mode = o.optString("mode", "exact"); points = arr("points").joinToString("\n") { it.toString() }; need = o.optInt("need", 0)
            arr("wrong").forEach { w -> (w as? JSONArray)?.let { wrong.add(it.optString(0) to it.optInt(1)) } } }
        "match" -> { val l = arr("left"); val r = arr("right"); val key = arr("key")
            l.forEachIndexed { i, a -> pairs.add(arrayOf(a.toString(), r.getOrNull((key.getOrNull(i) as? Int) ?: i)?.toString() ?: "")) }
            while (pairs.size < 2) pairs.add(arrayOf("", "")) }
        "hot" -> { img = o.optString("img").ifEmpty { null }; ar = o.optDouble("ar", 1.0).toFloat()
            arr("key").forEach { s -> (s as? JSONObject)?.let { spots.add(Triple(it.optDouble("x").toFloat(), it.optDouble("y").toFloat(), it.optDouble("r").toFloat())) } } }
        "scene" -> arr("steps").forEach { s -> (s as? JSONObject)?.let { so ->
            steps.add(Step(so.optString("text")).apply {
                so.optJSONArray("choices")?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.let { c -> choices.add(Choice(c.optString("c"), c.optString("fb"), c.opt("go") ?: "bad")) } } }) } }
        "card" -> back = o.optString("back")
    }
}

/** An item as the server takes it. */
private fun write(it: Item): JSONObject = JSONObject().apply {
    put("t", it.t); put("q", it.q.trim()); it.id?.let { id -> put("id", id) }
    if (it.body.isNotBlank() && it.t != "card") put("body", it.body.trim())
    val o = dLines(it.opts)
    when (it.t) {
        "one" -> { put("opts", JSONArray(o)); put("key", it.one?.takeIf { k -> k < o.size } ?: JSONObject.NULL) }
        "many" -> { put("opts", JSONArray(o)); put("key", JSONArray(it.many.filter { k -> k < o.size }.sorted())) }
        "order" -> put("opts", JSONArray(o))
        "tf" -> put("key", it.tf)
        "text" -> when (it.mode) {
            "points" -> { val ps = dLines(it.points); put("mode", "points"); put("points", JSONArray(ps)); put("need", (if (it.need in 1..ps.size) it.need else ps.size).coerceAtLeast(1)) }
            "review" -> { put("mode", "review"); put("key", JSONArray(dLines(it.accepted))) }
            else -> put("key", JSONArray(dLines(it.accepted)))
        }
        "match" -> put("pairs", JSONArray(it.pairs.map { p -> JSONArray(listOf(p[0].trim(), p[1].trim())) }))
        "hot" -> { put("img", it.img ?: ""); put("ar", it.ar.toDouble())
            put("key", JSONArray(it.spots.map { s -> JSONObject().put("x", s.first.toDouble()).put("y", s.second.toDouble()).put("r", s.third.toDouble()) })) }
        "scene" -> put("steps", JSONArray(it.steps.map { s -> JSONObject().put("text", s.text.trim())
            .put("choices", JSONArray(s.choices.map { c -> JSONObject().put("c", c.c.trim()).put("fb", c.fb.trim()).put("go", c.go) })) }))
        "card" -> put("back", it.back.trim())
    }
}

@Composable
private fun Lbl(text: String) = Text(text, style = MaterialTheme.typography.labelLarge, color = LocalLook.current.muted, modifier = Modifier.padding(top = 4.dp))

@Composable
private fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = LocalLook.current.muted)

@Composable
private fun Field(value: String, label: String, max: Int, rows: Int = 1, modifier: Modifier = Modifier.fillMaxWidth(), change: (String) -> Unit) =
    OutlinedTextField(value, { change(it.take(max)) }, colors = fieldColors(), label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }, minLines = rows,
        modifier = modifier, textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))

/** Each set gets its own fresh state: from one set's editor straight to "new", the old items stayed and were saved as
 *  a copy. */
@Composable
fun DrillEditPage(st: AppState, id: String) = androidx.compose.runtime.key(id) { DrillEditBody(st, id) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DrillEditBody(st: AppState, id: String) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cats = Repo.cats()
    var kind by remember { mutableStateOf("quiz") }
    var cat by remember { mutableStateOf(cats.firstOrNull()?.optString("id") ?: "") }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    val items = remember { mutableStateListOf<Item>() }
    var loaded by remember { mutableStateOf(id.isEmpty()) }
    var gone by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }
    var picFor by remember { mutableStateOf<Item?>(null) }
    val tmp = remember { File(File(ctx.cacheDir, "photos").apply { mkdirs() }, "drill.jpg") }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        val it = picFor; picFor = null
        if (u != null && it != null) try {
            ctx.contentResolver.openInputStream(u)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            val url = jpegOf(tmp, 1400)
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(tmp.path, o)
            if (url != null && o.outWidth > 0) { it.img = url; it.ar = o.outHeight.toFloat() / o.outWidth; it.spots.clear() } else err = T["s.drill:img"]
        } catch (_: Exception) { err = T["s.drill:img"] }
    }
    // what the editor holds, as it would be saved; compared with what it held once loaded
    fun now() = JSONObject().put("kind", kind).put("cat", cat).put("title", title.trim()).put("desc", desc.trim()).put("items", JSONArray(items.map { write(it) })).toString()
    var start by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(loaded) { if (loaded && start == null) start = now() }
    LeaveGuard(st) { start != null && now() != start }
    LaunchedEffect(id) {
        if (id.isEmpty()) { if (items.isEmpty()) items.add(fresh("one")); return@LaunchedEffect }
        val d = st.io { Net.get("/api/drill/$id/edit") }.getOrNull()?.takeIf { it.ok }?.json?.optJSONObject("drill")
        if (d == null) gone = true else {
            kind = d.optString("kind", "quiz"); cat = d.optString("cat"); title = d.optString("title"); desc = d.optString("desc")
            d.optJSONArray("items")?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.let { items.add(read(it)) } }
        }
        loaded = true
    }
    if (gone) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(T["s.drill:gone"], color = k.muted) }; return }
    if (!loaded) { LinearProgressIndicator(Modifier.fillMaxWidth(), color = k.primary, trackColor = k.line); return }

    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Lbl(T["s.db.kind"])
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("quiz", "walk", "task").forEach { x -> KChip(T["s.dr.k.$x"], kind == x, icon = dKindIcon(x)) {
                        // nothing written yet: the first items follow the kind; written items stay
                        if (x != kind && items.all { it.empty() }) { items.clear(); kindStart(x).forEach { items.add(fresh(it)) } }
                        kind = x } } }
                Note(T["s.dr.kH.$kind"])
                Lbl(T["s.db.cat"])
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.forEach { c -> KChip(Repo.name(c, T.lang), cat == c.optString("id"), icon = catIcon(c.optString("icon"))) { cat = c.optString("id") } } }
                Field(title, T["s.db.name"], 120) { title = it; err = "" }
                Field(desc, T["s.db.desc"], 2000, rows = 2) { desc = it }
            }
        }
        Text(T["s.db.items"], style = MaterialTheme.typography.titleMedium, color = k.text, modifier = Modifier.padding(top = 4.dp))
        // each item keeps its own fields when it moves: keyed by the item, not by its place (the arrows looked dead)
        items.forEachIndexed { i, it -> androidx.compose.runtime.key(System.identityHashCode(it)) {
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(dItemIcon(it.t), null, tint = k.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(T["s.db.n", "n" to i + 1] + " · " + T["s.db.t.${it.t}"], style = MaterialTheme.typography.titleSmall, color = k.text, modifier = Modifier.weight(1f))
                        IconButton({ items.add(i - 1, items.removeAt(i)) }, Modifier.size(38.dp), enabled = i > 0) { Icon(Icons.Outlined.ArrowUpward, T["s.dr.up"], tint = if (i > 0) k.muted else k.line) }
                        IconButton({ items.add(i + 1, items.removeAt(i)) }, Modifier.size(38.dp), enabled = i < items.size - 1) { Icon(Icons.Outlined.ArrowDownward, T["s.dr.down"], tint = if (i < items.size - 1) k.muted else k.line) }
                        IconButton({ items.removeAt(i) }, Modifier.size(38.dp)) { Icon(Icons.Outlined.Delete, T["s.db.rm"], tint = k.warn) }
                    }
                    Field(it.q, T[when (it.t) { "info" -> "s.db.qInfo"; "do" -> "s.db.qDo"; "match" -> "s.db.qMatch"; "hot" -> "s.db.qHot"; "scene" -> "s.db.qScene"; "card" -> "s.db.qCard"; else -> "s.db.q" }], 500) { v -> it.q = v; err = "" }
                    if (it.t != "card") Field(it.body, T[if (it.t == "info") "s.db.body" else "s.db.bodyQ"], 4000, rows = if (it.t == "info") 5 else 2) { v -> it.body = v }
                    val opts = dLines(it.opts)
                    when (it.t) {
                        "one", "many", "order" -> {
                            Field(it.opts, T[if (it.t == "order") "s.db.optsOrder" else "s.db.opts"], 2000, rows = 4) { v -> it.opts = v; err = "" }
                            if (it.t != "order") {
                                Lbl(T[if (it.t == "one") "s.db.right1" else "s.db.right"])
                                if (opts.isEmpty()) Note(T["s.db.optsFirst"])
                                else FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    opts.forEachIndexed { j, o ->
                                        if (it.t == "one") KChip(o, it.one == j) { it.one = j; err = "" }
                                        else KChip(o, j in it.many) { it.many = if (j in it.many) it.many - j else it.many + j; err = "" } } }
                            }
                        }
                        "tf" -> { Lbl(T["s.db.tfKey"])
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { KChip(T["s.dr.true"], it.tf) { it.tf = true }; KChip(T["s.dr.false"], !it.tf) { it.tf = false } } }
                        "text" -> {
                            Lbl(T["s.r22.tm.h"])
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("exact", "points", "review").forEach { m -> KChip(T["s.r22.tm.$m"], it.mode == m) { it.mode = m; err = "" } } }
                            Note(T["s.r22.tm.${it.mode}H"])
                            if (it.mode == "points") {
                                Field(it.points, T["s.r22.pts"], 1600, rows = 4) { v -> it.points = v; err = "" }
                                val n = dLines(it.points).size
                                if (n > 1) { Lbl(T["s.r22.need"])
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (1..n).forEach { x -> KChip(if (x == n) "$x (${T["s.r22.needAll"]})" else "$x", (if (it.need in 1..n) it.need else n) == x) { it.need = x } } } }
                            } else if (it.mode == "review") Field(it.accepted, T["s.r22.sample"], 1000, rows = 3) { v -> it.accepted = v; err = "" }
                            else {
                            Field(it.accepted, T["s.db.textKey"], 600, rows = 3) { v -> it.accepted = v; err = "" }
                            Note(T["s.db.textKeyH"])
                            if (it.wrong.isNotEmpty()) {
                                Lbl(T["s.db.wrongT"]); Note(T["s.db.wrongH"])
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    it.wrong.toList().forEach { w -> KChip(w.first + " · " + T["s.db.wrongN", "n" to w.second], false, icon = Icons.Outlined.Add) {
                                        if (dLines(it.accepted).size >= 5) scope.launch { st.snack.showSnackbar(T["s.db.max5"]) }
                                        else { it.accepted = (dLines(it.accepted) + w.first).joinToString("\n"); it.wrong.remove(w) } } } }
                            }
                            }
                        }
                        "match" -> {
                            Note(T["s.db.pairs"])
                            it.pairs.forEachIndexed { j, p ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Field(p[0], T["s.db.pairL"], 200, modifier = Modifier.weight(1f)) { v -> it.pairs[j] = arrayOf(v, p[1]); err = "" }
                                    Icon(Icons.Outlined.SyncAlt, null, tint = k.muted, modifier = Modifier.size(16.dp))
                                    Field(p[1], T["s.db.pairR"], 200, modifier = Modifier.weight(1f)) { v -> it.pairs[j] = arrayOf(p[0], v); err = "" }
                                    if (it.pairs.size > 2) IconButton({ it.pairs.removeAt(j) }, Modifier.size(36.dp)) { Icon(Icons.Outlined.Close, T["s.db.rm"], tint = k.muted) }
                                }
                            }
                            if (it.pairs.size < 8) KOutlined({ it.pairs.add(arrayOf("", "")) }) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.db.pairAdd"]) }
                        }
                        "hot" -> {
                            val img = it.img
                            if (img != null) {
                                Note(T["s.db.spotsH"])
                                Box(Modifier.fillMaxWidth().aspectRatio((1f / it.ar).coerceIn(.1f, 10f)).clip(RoundedCornerShape(k.rs)).pointerInput(it, it.sz) {
                                    detectTapGestures { o -> if (it.spots.size < 5) { it.spots.add(Triple(o.x / size.width, o.y / size.height, SPOT[it.sz] ?: .08f)); err = "" } }
                                }) {
                                    Pic(img, Modifier.fillMaxSize(), fill = true)
                                    Canvas(Modifier.fillMaxSize()) {
                                        it.spots.forEach { s ->
                                            val c = Offset(s.first * size.width, s.second * size.height); val r = s.third * size.width
                                            drawCircle(k.primary.copy(alpha = .25f), r, c); drawCircle(k.primary, r, c, style = Stroke(2.dp.toPx())) }
                                    }
                                }
                                Lbl(T["s.db.spotSize"])
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("s", "m", "l").forEach { z -> KChip(T["s.db.spot${z.uppercase()}"], it.sz == z) { it.sz = z } } }
                                if (it.spots.isEmpty()) Note(T["s.db.spotNone"])
                                else TextButton({ it.spots.removeAt(it.spots.size - 1) }) { Icon(Icons.Outlined.Undo, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(T["s.db.spotUndo"]) }
                            }
                            KOutlined({ picFor = it; gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                                Icon(Icons.Outlined.AddPhotoAlternate, null); Spacer(Modifier.width(6.dp)); Text(T[if (img != null) "s.db.imgChange" else "s.db.imgPick"]) }
                        }
                        "scene" -> {
                            Lbl(T["s.db.steps"])
                            it.steps.forEachIndexed { si, s ->
                                Panel(tone = k.surface2) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(T["s.db.step", "n" to si + 1], style = MaterialTheme.typography.titleSmall, color = k.text, modifier = Modifier.weight(1f))
                                            if (it.steps.size > 1) IconButton({
                                                it.steps.removeAt(si)
                                                // choices that led to the removed step become mistakes, later steps move up
                                                it.steps.forEach { x -> x.choices.forEach { c -> (c.go as? Int)?.let { g -> if (g == si) c.go = "bad" else if (g > si) c.go = g - 1 } } }
                                            }) { Icon(Icons.Outlined.Delete, T["s.db.stepRm"], tint = k.warn) }
                                        }
                                        Field(s.text, T["s.db.stepText"], 1000, rows = 2) { v -> s.text = v; err = "" }
                                        s.choices.forEachIndexed { ci, c ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Field(c.c, T["s.db.choice"] + " " + (ci + 1), 200, modifier = Modifier.weight(1f)) { v -> c.c = v; err = "" }
                                                if (s.choices.size > 2) IconButton({ s.choices.removeAt(ci) }, Modifier.size(36.dp)) { Icon(Icons.Outlined.Close, T["s.db.rm"], tint = k.muted) }
                                            }
                                            Field(c.fb, T["s.db.fb"], 600) { v -> c.fb = v }
                                            Note(T["s.db.go"])
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                KChip(T["s.db.goEnd"], c.go == "end") { c.go = "end"; err = "" }
                                                KChip(T["s.db.goBad"], c.go == "bad") { c.go = "bad"; err = "" }
                                                it.steps.indices.filter { z -> z != si }.forEach { z -> KChip(T["s.db.goStep", "n" to z + 1], c.go == z) { c.go = z; err = "" } }
                                            }
                                        }
                                        if (s.choices.size < 4) TextButton({ s.choices.add(Choice()) }) { Icon(Icons.Outlined.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(T["s.db.choiceAdd"]) }
                                    }
                                }
                            }
                            if (it.steps.size < 10) KOutlined({ it.steps.add(Step().apply { choices.add(Choice(go = "end")); choices.add(Choice(go = "bad")) }) }) {
                                Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.db.stepAdd"]) }
                        }
                        "card" -> Field(it.back, T["s.db.back"], 1000, rows = 3) { v -> it.back = v; err = "" }
                    }
                }
            }
        } }
        if (items.size < 40) Panel {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Lbl(T["s.db.add"].trimEnd(':'))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (KIND_TYPES[kind] ?: TYPES).forEach { ty -> KChip(T["s.db.t.$ty"], false, icon = dItemIcon(ty)) { items.add(fresh(ty)); err = "" } } }
            }
        }
        if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, textDirection = Auto))
        KButton({
            busy = true; err = ""
            val drill = JSONObject().put("kind", kind).put("cat", cat).put("title", title.trim()).put("desc", desc.trim()).put("items", JSONArray(items.map { write(it) }))
            if (id.isNotEmpty()) drill.put("id", id)
            scope.launch {
                val r = st.io { Net.post("/api/drill", JSONObject().put("drill", drill)) }.getOrNull()
                busy = false
                if (r?.ok == true) { st.io { Repo.refresh() }; st.changed(); st.backSaved(); st.snack.showSnackbar(T["s.db.saved"]) }
                else {
                    val e = r?.err(); val words = e?.let { x -> T["s.$x"].takeIf { w -> !w.startsWith("s.") } } ?: e?.let { x -> T["err", "e" to x] } ?: T["srv.off"]
                    err = if (r?.json?.has("item") == true) T["s.db.errAt", "n" to r.json.optInt("item") + 1, "x" to words] else words
                }
            }
        }, Modifier.fillMaxWidth(), enabled = !busy) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["s.db.save"]) }
        if (id.isNotEmpty()) KOutlined({ ask = true }, Modifier.fillMaxWidth(), enabled = !busy) { Icon(Icons.Outlined.Delete, null, tint = k.warn); Spacer(Modifier.width(6.dp)); Text(T["s.dr.del"], color = k.warn) }
        Spacer(Modifier.height(8.dp))
    }
    if (ask) AlertDialog(onDismissRequest = { ask = false }, containerColor = k.solid,
        title = { Text(T["s.dr.del"], color = k.text) },
        text = { Text(T["s.dr.delQ", "x" to title], style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text) },
        confirmButton = { TextButton({
            ask = false; busy = true
            scope.launch {
                val r = st.io { Net.post("/api/drill/$id/delete") }.getOrNull()
                busy = false
                if (r?.ok == true) { st.io { Repo.refresh() }; st.changed(); st.backSaved(); st.back(); st.snack.showSnackbar(T["s.db.deleted"]) }
                else err = r?.err()?.let { x -> T["s.$x"].takeIf { w -> !w.startsWith("s.") } } ?: T["srv.off"]
            }
        }) { Text(T["s.dr.del"], color = k.warn) } },
        dismissButton = { TextButton({ ask = false }) { Text(T["s.db.cancel"]) } })
}
