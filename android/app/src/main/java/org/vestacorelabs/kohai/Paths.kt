package org.vestacorelabs.kohai

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/*
 * The onboarding path editor, as on the site: the organization's path and the paths by job and by unit, the items in each
 * stage (read a post, a tool, a note, a hands-on task with or without a photo, a practice set, a sign-off, a ride-along),
 * the questions of an item, and the organization's stages and timing.
 */

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = LocalLook.current.muted, modifier = modifier)

@Composable
private fun Label(text: String) = Text(text, style = MaterialTheme.typography.labelLarge, color = LocalLook.current.muted, modifier = Modifier.padding(top = 4.dp))

/** Posts a path can point to: guides, issues and files the whole organization reads. */
private fun pathPosts() = Repo.posts().filter { !it.optBoolean("public") && it.optString("vis", "org").let { v -> v.isEmpty() || v == "org" } && !it.optBoolean("del") &&
    it.optString("type") in setOf("guide", "issue", "file") }

private fun quizCount(id: String) = Repo.D.optJSONObject("quiz")?.optJSONArray(id)?.length() ?: 0

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PathEditPage(st: AppState, key: String) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val items = remember(key) { mutableStateListOf<JSONObject>().apply { addAll(Repo.pathItems(key).map { JSONObject(it.toString()) }) } }
    val saved = remember(key) { Repo.pathItems(key).map { it.optString("id") }.toSet() }
    val stages = Repo.stages().map { it.optString("id") }
    var edit by remember { mutableStateOf<String?>(null) }
    var stage by remember { mutableStateOf(stages.firstOrNull() ?: "day") }
    var kind by remember { mutableStateOf("read") }
    var ref by remember { mutableStateOf("") }
    var drill by remember { mutableStateOf("") }
    var he by remember { mutableStateOf("") }
    var en by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf(false) }
    var with by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf("") }   // "post" or "drill": the picker that is open
    var dirty by remember { mutableStateOf(false) }
    LeaveGuard(st) { dirty }
    val inOnb = Repo.D.optJSONObject("onboard")?.length() ?: 0

    fun clear() { edit = null; ref = ""; drill = ""; he = ""; en = ""; photo = false; with = ""; err = "" }
    fun load(it: JSONObject) {
        edit = it.optString("id"); stage = it.optString("stage"); kind = kindOf(it); ref = it.optString("ref"); drill = it.optString("drill")
        he = it.optString("he"); en = it.optString("en"); photo = it.optInt("photo") == 1; with = it.optString("with"); err = ""
    }
    fun add() {
        when {
            kind == "read" && ref.isEmpty() -> { err = T["s.pe.needPost"]; return }
            kind == "drill" && drill.isEmpty() -> { err = T["s.pe.needDrill"]; return }
            kind !in setOf("read", "drill") && he.isBlank() && en.isBlank() -> { err = T["s.pe.needText"]; return }
        }
        val it = JSONObject().put("id", edit ?: ("pi" + java.lang.Long.toString(System.currentTimeMillis(), 36) + (1..3).map { "abcdefghijklmnopqrstuvwxyz0123456789".random() }.joinToString("")))
            .put("stage", stage)
        when (kind) {
            "read" -> it.put("kind", "read").put("ref", ref)
            "drill" -> it.put("kind", "drill").put("drill", drill)
            else -> {
                // a sign-off and a ride-along are tasks with a flag, as the site keeps them
                it.put("kind", if (kind in setOf("sign", "ride")) "task" else kind)
                if (he.isNotBlank()) it.put("he", he.trim().take(300)); if (en.isNotBlank()) it.put("en", en.trim().take(300))
                if (kind == "sign") it.put("sign", 1)
                if (kind == "ride") { it.put("ride", 1); if (with.isNotBlank()) it.put("with", with.trim().take(80)) }
                if (kind == "task" && photo) it.put("photo", 1)
            }
        }
        val at = items.indexOfFirst { x -> x.optString("id") == edit }
        if (at >= 0) items[at] = it else items.add(it)
        dirty = true; val keepStage = stage; val keepKind = kind; clear(); stage = keepStage; kind = keepKind
    }
    fun move(i: Int, d: Int) {
        val same = items.indices.filter { items[it].optString("stage") == items[i].optString("stage") }
        val at = same.indexOf(i) + d; if (at < 0 || at >= same.size) return
        val j = same[at]; val x = items[i]; items[i] = items[j]; items[j] = x; dirty = true
    }
    fun save() {
        val arr = JSONArray(); items.forEach { arr.put(it) }
        scope.launch {
            val r = st.io { if (key.isEmpty()) Repo.edit(listOf("path")) { it.put("path", arr) }
                else Repo.edit(listOf("paths")) { p -> val ps = p.getJSONObject("paths"); if (arr.length() > 0) ps.put(key, arr) else ps.remove(key) } }.getOrNull()
            st.changed()
            if (r?.ok == true) { dirty = false; st.snack.showSnackbar(T["s.pe.saved"]) }
            else st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, 60.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(pathName(key), style = MaterialTheme.typography.titleLarge, color = k.text)
                Hint(T["s.pe.lead"] + if (inOnb > 0) " " + T["s.pe.usedBy", "n" to inOnb] else "")
            }
        }
        stages.forEach { sid ->
            val list = items.withIndex().filter { it.value.optString("stage") == sid }
            item(key = "s:$sid") {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Flag, null, tint = k.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(stageName(sid), style = MaterialTheme.typography.titleMedium, color = k.text)
                }
            }
            if (list.isEmpty()) item(key = "e:$sid") { Hint(T["s.pe.none"]) }
            items(list, key = { "i:" + it.value.optString("id") }) { (i, it) ->
                Panel(pad = PaddingValues(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), tone = if (edit == it.optString("id")) k.tonal else null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(kindIcon(kindOf(it)), null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(itemTitle(it), style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content, fontWeight = FontWeight.Medium), color = k.text,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val q = quizCount(it.optString("id"))
                            Hint(listOfNotNull(T["s.path.${kindOf(it)}"], if (it.optInt("photo") == 1) T["s.pe.photo"] else null,
                                if (q > 0) (if (q == 1) T["s.pe.quiz1"] else T["s.pe.quizN", "n" to q]) else null).joinToString(" · "))
                        }
                        IconButton({ move(i, -1) }) { Icon(Icons.Outlined.ArrowUpward, T["s.pe.up"], tint = k.muted) }
                        IconButton({ move(i, 1) }) { Icon(Icons.Outlined.ArrowDownward, T["s.pe.down"], tint = k.muted) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton({ load(it) }) { Icon(Icons.Outlined.Edit, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(T["s.pe.editItem"]) }
                        if (kindOf(it) in setOf("read", "tool") && it.optString("id") in saved)
                            TextButton({ st.go(Screen.Page("pquiz", it.optString("id"))) }) { Icon(Icons.Outlined.Quiz, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(T["s.pe.quiz"]) }
                        TextButton({ items.removeAt(i); dirty = true; if (edit == it.optString("id")) clear() }) {
                            Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp), tint = k.warn); Spacer(Modifier.width(4.dp)); Text(T["s.pe.del"], color = k.warn) }
                    }
                }
            }
        }
        // the form: a new item, or the one being edited
        item(key = "form") {
            Panel(modifier = Modifier.padding(top = 10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(T[if (edit != null) "s.pe.update" else "s.pe.add"], style = MaterialTheme.typography.titleSmall, color = k.text)
                    Label(T["s.pe.stage"])
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { stages.forEach { s -> KChip(stageName(s), stage == s) { stage = s } }
                        // more stages than day, week and month: the organization's timeline, edited here
                        if (Repo.isAdmin()) KChip(T["s.stg.title"], false, icon = Icons.Outlined.Edit) { st.go(Screen.Page("stages")) } }
                    Label(T["s.pe.kind"])
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("read", "tool", "note", "task", "drill", "sign", "ride").forEach { x -> KChip(T["s.path.$x"], kind == x, icon = kindIcon(x)) { kind = x; err = "" } } }
                    when (kind) {
                        "read" -> {
                            Label(T["s.pe.post"])
                            val posts = pathPosts()
                            if (posts.isEmpty()) Hint(T["s.pe.noPosts"])
                            else KOutlined({ pick = "post" }, Modifier.fillMaxWidth()) { Text(Repo.post(ref)?.optString("title") ?: T["s.pe.pickPost"], maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        "drill" -> {
                            Label(T["s.pe.drill"])
                            if (Repo.list("drills").isEmpty()) Hint(T["s.pe.noDrills"])
                            else KOutlined({ pick = "drill" }, Modifier.fillMaxWidth()) {
                                Text(Repo.list("drills").firstOrNull { it.optString("id") == drill }?.optString("title") ?: T["s.pe.pickDrill"], maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        else -> {
                            OutlinedTextField(he, { he = it; err = "" }, colors = fieldColors(), label = { Text(T["s.pe.textHe"]) }, modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl))
                            OutlinedTextField(en, { en = it; err = "" }, colors = fieldColors(), label = { Text(T["s.pe.textEn"]) }, modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                            if (kind == "task") Row(Modifier.fillMaxWidth().clickable { photo = !photo }, verticalAlignment = Alignment.CenterVertically) {
                                Text(T["s.pe.photo"], color = k.text, modifier = Modifier.weight(1f))
                                Switch(photo, { photo = it }, colors = SwitchDefaults.colors(checkedTrackColor = k.primary, checkedThumbColor = k.onPrimary)) }
                            if (kind == "ride") OutlinedTextField(with, { with = it }, colors = fieldColors(), label = { Text(T["s.pe.with"]) }, modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content))
                            if (kind == "sign") Hint(T["s.pe.signH"])
                        }
                    }
                    if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        KOutlined({ add() }) { Icon(if (edit != null) Icons.Outlined.Save else Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T[if (edit != null) "s.pe.update" else "s.pe.add"]) }
                        if (edit != null) TextButton({ clear() }) { Text(T["s.pe.cancel"]) }
                    }
                }
            }
        }
        item(key = "save") {
            KButton({ save() }, Modifier.fillMaxWidth().padding(top = 6.dp), enabled = dirty) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["x.save"]) }
        }
    }
    if (pick.isNotEmpty()) {
        val opts = if (pick == "post") pathPosts().map { it.optString("id") to it.optString("title") } else Repo.list("drills").map { it.optString("id") to it.optString("title") }
        AlertDialog(onDismissRequest = { pick = "" }, containerColor = k.solid,
            title = { Text(T[if (pick == "post") "s.pe.pickPost" else "s.pe.pickDrill"], style = MaterialTheme.typography.titleMedium, color = k.text) },
            text = { LazyColumn { items(opts, key = { it.first }) { (id, t) ->
                Choice(t, "", if (pick == "post") ref == id else drill == id) { if (pick == "post") ref = id else drill = id; err = ""; pick = "" } } } },
            confirmButton = { TextButton({ pick = "" }) { Text(T["cancel"]) } })
    }
}

/** A new path: for a unit (the ones I edit or manage) or for a job (the built-in list and the organization's own). */
@Composable
fun PathNewPage(st: AppState, what: String) {
    val k = LocalLook.current
    var q by remember { mutableStateOf("") }
    val has = Repo.D.optJSONObject("paths")
    fun open(key: String) { st.stack[st.stack.size - 1] = Screen.Page("pathedit", key) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, 60.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { Hint(T["s.pt.rule"]) }
        if (what == "unit") {
            val us = Repo.units().filter { (canBuildPath() || Repo.canIn("edit_all", it.optString("id")) || Repo.canIn("manage_users", it.optString("id"))) && has?.has("unit:" + it.optString("id")) != true }
            if (us.isEmpty()) item { Hint(T["s.pt.unitNote"]) }
            items(us, key = { "u:" + it.optString("id") }) { u ->
                Panel(onClick = { open("unit:" + u.optString("id")) }, pad = PaddingValues(12.dp)) { Text(Repo.name(u, T.lang), color = k.text, style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content)) }
            }
        } else {
            item { SearchField(q, { q = it }, T["x.search"]) }
            val jobs = Jobs.list().filter { has?.has("job:" + it.optString("id")) != true }
                .filter { q.isBlank() || it.optString("he").contains(q.trim(), true) || it.optString("en").contains(q.trim(), true) }
            items(jobs.take(200), key = { "j:" + it.optString("id") }) { j ->
                Panel(onClick = { open("job:" + j.optString("id")) }, pad = PaddingValues(12.dp)) {
                    Text(j.optString(T.lang).ifEmpty { j.optString("en") }, color = k.text, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content)) }
            }
        }
    }
}

/** The organization's stages: names in both languages, the day each starts, and a goal. */
@Composable
fun StagesPage(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val rows = remember { mutableStateListOf<JSONObject>().apply {
        addAll(Repo.stages().map { s -> JSONObject(s.toString()).also { o ->
            if (o.optString("he").isEmpty() && o.optString("en").isEmpty()) { o.put("he", SiteText.HE["s.path." + o.optString("id")] ?: ""); o.put("en", SiteText.EN["s.path." + o.optString("id")] ?: "") } } })
    } }
    var tick by remember { mutableStateOf(0) }
    var err by remember { mutableStateOf("") }
    fun set(i: Int, f: String, v: Any) { rows[i] = JSONObject(rows[i].toString()).put(f, v); tick++ }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        @Suppress("UNUSED_VARIABLE") val t = tick
        Hint(T["s.stg.lead"])
        Hint(T["s.r22.stg.dayH"])
        rows.forEachIndexed { i, s ->
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = k.numFont), color = k.primary, modifier = Modifier.weight(1f))
                        IconButton({ if (i > 0) { val x = rows[i]; rows[i] = rows[i - 1]; rows[i - 1] = x } }) { Icon(Icons.Outlined.ArrowUpward, T["s.pe.up"], tint = k.muted) }
                        IconButton({ if (i < rows.size - 1) { val x = rows[i]; rows[i] = rows[i + 1]; rows[i + 1] = x } }) { Icon(Icons.Outlined.ArrowDownward, T["s.pe.down"], tint = k.muted) }
                        if (rows.size > 1) IconButton({ rows.removeAt(i) }) { Icon(Icons.Outlined.Delete, T["s.stg.rm"], tint = k.warn) }
                    }
                    OutlinedTextField(s.optString("he"), { set(i, "he", it.take(60)) }, colors = fieldColors(), label = { Text(T["s.stg.nameHe"]) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl))
                    OutlinedTextField(s.optString("en"), { set(i, "en", it.take(60)) }, colors = fieldColors(), label = { Text(T["s.stg.nameEn"]) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                    OutlinedTextField(s.optInt("day", 0).toString(), { v -> set(i, "day", (v.filter { c -> c.isDigit() }.take(3).toIntOrNull() ?: 0).coerceIn(0, 400)) }, colors = fieldColors(),
                        label = { Text(T["s.stg.day"]) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
                        supportingText = { Text(stageWin(i, rows.toList())) })
                    val gk = if (T.rtl) "goalHe" else "goalEn"
                    OutlinedTextField(s.optString(gk), { set(i, gk, it.take(300)) }, colors = fieldColors(), label = { Text(T["s.stg.goal"]) }, minLines = 2,
                        modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content))
                }
            }
        }
        KOutlined({ if (rows.size >= 12) err = T["s.stg.max"] else rows.add(JSONObject().put("id", "s" + java.lang.Long.toString(System.currentTimeMillis(), 36).takeLast(6))
            .put("he", "").put("en", "").put("day", (rows.lastOrNull()?.optInt("day") ?: 0) + 7)) }, Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.stg.add"]) }
        if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
        KButton({
            if (rows.any { it.optString("he").isBlank() && it.optString("en").isBlank() }) { err = T["s.stg.need"]; return@KButton }
            val clean = JSONArray(); rows.forEach { s -> clean.put(JSONObject().put("id", s.optString("id")).also { o ->
                listOf("he", "en", "goalHe", "goalEn").forEach { f -> s.optString(f).trim().takeIf { it.isNotEmpty() }?.let { o.put(f, it) } }; o.put("day", s.optInt("day", 0)) }) }
            val ids = rows.map { it.optString("id") }.toSet(); val first = rows.first().optString("id")
            fun remap(a: JSONArray?): Pair<JSONArray, Int> { val out = JSONArray(); var n = 0
                for (i in 0 until (a?.length() ?: 0)) a!!.optJSONObject(i)?.let { it2 -> if (it2.optString("stage") !in ids) { n++; out.put(JSONObject(it2.toString()).put("stage", first)) } else out.put(it2) }
                return out to n }
            scope.launch {
                var moved = 0
                val r = st.io { Repo.edit(listOf("org", "path", "paths", "pextra")) { p ->
                    p.getJSONObject("org").put("stages", clean)
                    remap(p.optJSONArray("path")).let { (a, n) -> p.put("path", a); moved += n }
                    listOf("paths", "pextra").forEach { kk -> val o = p.getJSONObject(kk); o.keys().asSequence().toList().forEach { x -> remap(o.optJSONArray(x)).let { (a, n) -> o.put(x, a); moved += n } } }
                } }.getOrNull()
                st.changed()
                st.snack.showSnackbar(if (r?.ok == true) (if (moved > 0) T["s.stg.moved", "x" to stageName(first)] else T["s.stg.saved"])
                    else T["err", "e" to (r?.err() ?: T["srv.off"])])
            }
        }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["s.stg.save"]) }
        Spacer(Modifier.height(8.dp))
    }
}

/** The questions of one item, with the right answer first, as the site's editor keeps them. */
@Composable
fun QuestionsPage(st: AppState, item: String) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val qs = remember(item) { mutableStateListOf<Array<String>>() }   // he, en, answers he (lines), answers en (lines)
    var loaded by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(item) {
        st.io { Net.get("/api/admin/quiz/$item") }.getOrNull()?.json?.optJSONArray("qs")?.let { a ->
            for (i in 0 until a.length()) a.optJSONObject(i)?.let { q ->
                fun lines(l: String) = q.optJSONObject("o")?.optJSONArray(l)?.let { o -> (0 until o.length()).joinToString("\n") { o.optString(it) } } ?: ""
                qs.add(arrayOf(q.optString("he"), q.optString("en"), lines("he"), lines("en")))
            }
        }
        loaded = true
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        @Suppress("UNUSED_VARIABLE") val t = tick
        Text(Repo.pathItems("").plus(Repo.D.optJSONObject("paths")?.let { p -> p.keys().asSequence().flatMap { Repo.pathItems(it).asSequence() }.toList() } ?: emptyList())
            .firstOrNull { it.optString("id") == item }?.let { itemTitle(it) } ?: "", style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content), color = k.text)
        Hint(T["s.pq.lead"])
        if (loaded && qs.isEmpty()) Hint(T["s.pq.none"])
        qs.forEachIndexed { i, q ->
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(T["s.pq.q", "n" to i + 1], style = MaterialTheme.typography.titleSmall, color = k.text, modifier = Modifier.weight(1f))
                        IconButton({ qs.removeAt(i) }) { Icon(Icons.Outlined.Delete, T["s.pq.remove"], tint = k.warn) }
                    }
                    listOf(Triple(0, "s.pq.qHe", TextDirection.Rtl), Triple(1, "s.pq.qEn", TextDirection.Ltr), Triple(2, "s.pq.oHe", TextDirection.Rtl), Triple(3, "s.pq.oEn", TextDirection.Ltr)).forEach { (f, l, dir) ->
                        OutlinedTextField(q[f], { v -> q[f] = v; tick++ }, colors = fieldColors(), label = { Text(T[l]) }, minLines = if (f >= 2) 3 else 1,
                            modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = dir))
                    }
                    Hint(T["s.pq.right"])
                }
            }
        }
        KOutlined({ if (qs.size < 10) qs.add(arrayOf("", "", "", "")) }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.pq.add"]) }
        if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
        KButton({
            fun lines(s: String) = s.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val out = JSONArray()
            for (q in qs) {
                val oh = lines(q[2]); val oe = lines(q[3])
                val okHe = q[0].isNotBlank() && oh.size in 2..5; val okEn = q[1].isNotBlank() && oe.size in 2..5
                if (!(okHe || okEn) || (okHe && okEn && oh.size != oe.size)) { err = T["s.pq.bad"]; return@KButton }
                out.put(JSONObject().put("he", q[0].trim()).put("en", q[1].trim()).put("o", JSONObject().put("he", JSONArray(oh)).put("en", JSONArray(oe))))
            }
            err = ""
            scope.launch {
                val r = st.io { Net.post("/api/admin/quiz/$item", JSONObject().put("qs", out)) }.getOrNull()
                if (r?.ok == true) { st.io { Repo.refresh() }; st.changed(); st.snack.showSnackbar(T["s.pq.saved"]) }
                else err = if (r?.json?.optString("error") == "quiz:shape") T["s.pq.bad"] else T["err", "e" to (r?.err() ?: T["srv.off"])]
            }
        }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["x.save"]) }
        Spacer(Modifier.height(8.dp))
    }
}
