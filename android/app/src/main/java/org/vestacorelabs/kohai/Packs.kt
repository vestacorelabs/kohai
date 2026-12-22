package org.vestacorelabs.kohai

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/*
 * Content packs as a screen of the app. Before,
 * the packs were one row among the site's rarely used settings, and only system admins could reach them. Now they have
 * their own place in the admin menu, for everyone the server lets load them (admin, curate, edit_all), with the same
 * list, preview, load and remove as the site, against the same endpoints (/api/packs...).
 */

fun canPacks(): Boolean = Repo.isAdmin() || Repo.can("curate") || Repo.can("edit_all")

private fun loc(o: JSONObject?): String = o?.let { it.optString(T.lang).ifEmpty { it.optString("he").ifEmpty { it.optString("en") } } }.orEmpty()

private fun objs(a: JSONArray?): List<JSONObject> = a?.let { x -> (0 until x.length()).mapNotNull { x.optJSONObject(it) } } ?: emptyList()

private fun whenText(at: Long): String {
    if (at <= 0) return ""
    val ms = if (at < 1_000_000_000_000L) at * 1000 else at
    return java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, java.util.Locale(T.lang)).format(java.util.Date(ms))
}

private fun whereText(target: String): String {
    if (target.isEmpty() || target == "org") return T["s.pk.org"]
    val kind = target.substringBefore(':'); val id = target.substringAfter(':')
    return if (kind == "unit") Repo.list("units").firstOrNull { it.optString("id") == id }?.let { Repo.name(it, T.lang) } ?: id
    else Jobs.name(id)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PacksPage(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf("") }      // the pack whose preview is open
    var detail by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf("") }   // the pack whose "where to" form is open
    var removing by remember { mutableStateOf("") }  // the pack whose remove question is open
    var kind by remember { mutableStateOf("org") }
    var target by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(reload) {
        val r = st.io { Net.get("/api/packs") }.getOrNull()
        if (r?.ok == true) { list = objs(r.json?.optJSONArray("packs")); failed = false } else { failed = true; if (list == null) list = emptyList() }
    }
    if (!canPacks()) { Centered { Text(T.words("pack:perm"), color = k.muted) }; return }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(T["s.pk.h"], style = MaterialTheme.typography.bodyMedium, color = k.muted)
        val l = list
        when {
            l == null -> Text(T["loading"], color = k.muted)
            failed && l.isEmpty() -> Panel { Text(T["srv.off"], color = k.muted); TextButton({ reload++ }) { Text(T["retry"]) } }
            l.isEmpty() -> Panel { Text(T["s.pk.none"], color = k.muted) }
        }
        (l ?: emptyList()).forEach { p ->
            val id = p.optString("id")
            val done = p.optJSONObject("loaded")
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Inventory2, null, tint = k.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(loc(p.optJSONObject("title")), style = MaterialTheme.typography.titleMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
                }
                val desc = loc(p.optJSONObject("desc"))
                if (desc.isNotEmpty()) Text(desc, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.padding(top = 6.dp))
                Text(T["s.pk.n", "a" to p.optInt("posts"), "b" to p.optInt("drills"), "c" to p.optInt("path")], style = MaterialTheme.typography.bodySmall, color = k.muted, modifier = Modifier.padding(top = 4.dp))
                if (done != null) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = k.ok, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                    Text(T["s.pk.loaded", "d" to whenText(done.optLong("at")), "x" to whereText(done.optString("target"))], style = MaterialTheme.typography.bodySmall, color = k.ok)
                }
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KOutlined({
                        if (open == id) { open = ""; detail = null } else {
                            open = id; detail = null
                            scope.launch {
                                val r = st.io { Net.get("/api/packs/$id") }.getOrNull()
                                if (r?.ok == true) detail = r.json?.optJSONObject("pack") else { open = ""; st.snack.showSnackbar(r?.err() ?: T["srv.off"]) }
                            }
                        }
                    }) { Icon(Icons.Outlined.Visibility, null); Spacer(Modifier.width(6.dp)); Text(T["s.pk.view"]) }
                    if (done == null) KButton({ loading = if (loading == id) "" else id; removing = ""; kind = "org"; target = "" }) {
                        Icon(Icons.Outlined.Download, null); Spacer(Modifier.width(6.dp)); Text(T["s.pk.load"]) }
                    else KOutlined({ removing = if (removing == id) "" else id; loading = "" }) {
                        Icon(Icons.Outlined.Delete, null); Spacer(Modifier.width(6.dp)); Text(T["s.pk.rm"]) }
                }
                if (open == id) {
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = k.line)
                    val d = detail
                    if (d == null) Text(T["loading"], color = k.muted) else PackPreview(d)
                }
                if (loading == id) {
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = k.line)
                    Text(T["s.pk.to"], style = MaterialTheme.typography.titleSmall, color = k.text)
                    Text(T["s.pk.toH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                    FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("org" to Icons.Outlined.Apartment, "unit" to Icons.Outlined.AccountTree, "job" to Icons.Outlined.Badge).forEach { (x, ic) ->
                            KChip(T["s.pk.$x"], kind == x, icon = ic) { kind = x; target = "" } }
                    }
                    val options: List<Pair<String, String>> = when (kind) {
                        "unit" -> Repo.list("units").map { it.optString("id") to Repo.name(it, T.lang) }.sortedBy { it.second }
                        "job" -> Jobs.list().map { it.optString("id") to (it.optString(T.lang).ifEmpty { it.optString("en") }) }.filter { it.first.isNotEmpty() }.distinctBy { it.first }.sortedBy { it.second }
                        else -> emptyList()
                    }
                    if (options.isNotEmpty()) Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                        options.forEach { (oid, name) ->
                            Row(Modifier.fillMaxWidth().clickable { target = oid }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(target == oid, { target = oid })
                                Text(name, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text)
                            }
                        }
                    }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KButton({
                            busy = true
                            scope.launch {
                                val t = if (kind == "org") "org" else "$kind:$target"
                                val r = st.io { Net.post("/api/packs/$id/load", JSONObject().put("target", t)) }.getOrNull()
                                busy = false
                                if (r?.ok == true) {
                                    val j = r.json
                                    loading = ""; st.sync(); reload++
                                    st.snack.showSnackbar(T["s.pk.done", "a" to (j?.optInt("posts") ?: 0), "b" to (j?.optInt("drills") ?: 0), "c" to (j?.optInt("path") ?: 0)])
                                } else st.snack.showSnackbar(r?.err() ?: T["srv.off"])
                            }
                        }, enabled = !busy && (kind == "org" || target.isNotEmpty())) { Text(T["s.pk.load"]) }
                        TextButton({ loading = "" }) { Text(T["cancel"]) }
                    }
                }
                if (removing == id) {
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = k.line)
                    Text(T["s.pk.rmQ"], style = MaterialTheme.typography.titleSmall, color = k.text)
                    Text(T["s.pk.rmH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KButton({
                            busy = true
                            scope.launch {
                                val r = st.io { Net.post("/api/packs/$id/remove", JSONObject()) }.getOrNull()
                                busy = false
                                if (r?.ok == true) { removing = ""; st.sync(); reload++; st.snack.showSnackbar(T["s.pk.rmDone"]) }
                                else st.snack.showSnackbar(r?.err() ?: T["srv.off"])
                            }
                        }, enabled = !busy) { Text(T["s.pk.rm"]) }
                        TextButton({ removing = "" }) { Text(T["cancel"]) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackPreview(p: JSONObject) {
    val k = LocalLook.current
    val posts = objs(p.optJSONArray("posts")); val drills = objs(p.optJSONArray("drills")); val path = objs(p.optJSONArray("path"))
    @Composable fun Head(s: String) = Text(s, style = MaterialTheme.typography.titleSmall, color = k.text, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
    @Composable fun Line(icon: ImageVector, title: String, sub: String = "") = Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted)
        }
    }
    Head(T["s.pk.guides"])
    posts.forEach { Line(Icons.Outlined.MenuBook, it.optString("title"), it.optString("when")) }
    if (drills.isNotEmpty()) {
        Head(T["s.pk.drills"])
        drills.forEach { Line(Icons.Outlined.Quiz, it.optString("title"), T["s.pk.qs", "n" to (it.optJSONArray("items")?.length() ?: 0)]) }
    }
    if (path.isNotEmpty()) {
        Head(T["s.pk.path"])
        val byKey = posts.associateBy { it.optString("key") }; val dk = drills.associateBy { it.optString("key") }
        listOf("day", "week", "month").forEach { s ->
            val items = path.filter { it.optString("stage") == s }
            if (items.isNotEmpty()) {
                Text(T["s.pk.$s"], style = MaterialTheme.typography.labelLarge, color = k.primary, modifier = Modifier.padding(top = 4.dp))
                items.forEach { x ->
                    val post = byKey[x.optString("post")]; val drill = dk[x.optString("drill")]
                    when {
                        post != null -> Line(Icons.Outlined.MenuBook, post.optString("title"))
                        drill != null -> Line(Icons.Outlined.Quiz, drill.optString("title"))
                        else -> Line(if (x.optString("kind") == "task") Icons.Outlined.TaskAlt else Icons.Outlined.StickyNote2, loc(x))
                    }
                }
            }
        }
    }
}
