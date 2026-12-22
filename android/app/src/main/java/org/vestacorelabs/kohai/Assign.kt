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
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

/*
 * The same as the site (app_block.js, app/assign.py): practice given straight to a person, a unit
 * or a job, without a path or a mentor; written answers that wait for a person; and the queue of answers to check.
 */

private fun subtree(unit: String): Set<String> {
    val all = Repo.list("units"); val out = HashSet<String>(); var todo = listOf(unit)
    while (todo.isNotEmpty()) { val u = todo.first(); todo = todo.drop(1); if (out.add(u)) todo = todo + all.filter { it.optString("parent") == u }.map { it.optString("id") } }
    return out
}

/** The people an assignment reaches (the server's rule, r22.reach). */
fun reach(a: JSONObject): List<JSONObject> {
    val us = Repo.list("users").filter { !it.optBoolean("blocked") && !it.optBoolean("del") && (it.optJSONArray("units")?.length() ?: 0) > 0 }
    val t = a.optString("target")
    fun units(u: JSONObject) = u.optJSONArray("units")?.let { x -> (0 until x.length()).map { x.optString(it) } } ?: emptyList()
    return when (a.optString("kind")) {
        "user" -> us.filter { it.optString("id") == t }
        "unit" -> subtree(t).let { s -> us.filter { u -> units(u).any { it in s } } }
        "job" -> us.filter { it.optString("job") == t }
        else -> emptyList()
    }
}

fun passed(uid: String, did: String): Boolean = Repo.D.optJSONObject("drillres")?.optJSONObject(uid)?.optJSONObject(did)?.let { it.optBoolean("pass") || it.optInt("pass") == 1 } == true

/** The sets given to me that I did not pass yet, newest first: (drill, assignment). */
fun givenToMe(): List<Pair<JSONObject, JSONObject>> {
    val seen = HashSet<String>()
    return Repo.list("dassign").sortedByDescending { it.optLong("at") }.mapNotNull { a ->
        val did = a.optString("drill")
        val d = Repo.list("drills").firstOrNull { it.optString("id") == did }
        if (d == null || did in seen || passed(Repo.me, did) || reach(a).none { it.optString("id") == Repo.me }) null else { seen.add(did); d to a }
    }
}

fun reviewsToCheck(): List<JSONObject> = Repo.list("dreview").filter { it.optString("st") == "wait" && it.optString("uid") != Repo.me }

@Composable
private fun RowLine(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, warn: Boolean = false, onClick: () -> Unit) {
    val k = LocalLook.current
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (warn) k.warn else k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = if (warn) k.warn else k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** At the top of the Practice page: sent back to me, waiting for a check, and given to me. */
@Composable
fun GivenToMe(st: AppState) {
    val now = System.currentTimeMillis() / 1000
    val rv = Repo.list("dreview").filter { it.optString("uid") == Repo.me }
    val seen = HashSet<String>()
    val rows = mutableListOf<@Composable () -> Unit>()
    fun drill(id: String) = Repo.list("drills").firstOrNull { it.optString("id") == id }
    // sent back (inside onboarding), or a response to an answer outside it (it passed already
    rv.filter { val soft = it.optInt("soft") == 1
        it.optString("st") == "back" && (soft || !passed(Repo.me, it.optString("drill"))) && now - it.optLong("done") < (if (soft) 14 else 30) * 86400 }.forEach { r ->
        val d = drill(r.optString("drill")) ?: return@forEach; if (!seen.add(d.optString("id"))) return@forEach
        val soft = r.optInt("soft") == 1
        rows.add { RowLine(if (soft) Icons.Outlined.Chat else Icons.Outlined.Undo, d.optString("title"), T[if (soft) "s.r22.replyBy" else "s.r22.backBy", "n" to r.optString("by")] + (r.optString("note").takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""), warn = !soft) { st.go(Screen.Page("drill", d.optString("id"))) } }
    }
    rv.filter { it.optString("st") == "wait" }.forEach { r ->
        val d = drill(r.optString("drill")) ?: return@forEach; if (!seen.add(d.optString("id"))) return@forEach
        rows.add { RowLine(Icons.Outlined.HourglassTop, d.optString("title"), T["s.r22.myWait"]) { st.go(Screen.Page("drill", d.optString("id"))) } }
    }
    givenToMe().forEach { (d, a) -> if (seen.add(d.optString("id"))) rows.add { RowLine(Icons.Outlined.Assignment, d.optString("title"), T["s.r22.by", "n" to a.optString("by")]) { st.go(Screen.Page("drill", d.optString("id"))) } } }
    if (rows.isEmpty()) return
    Panel {
        PanelTitle(T["s.r22.mineT"], Icons.Outlined.Assignment)
        rows.forEachIndexed { i, r -> if (i > 0) HorizontalDivider(color = LocalLook.current.line); r() }
    }
}

/** The written answers waiting for my check: approve, or send back with a note. */
@Composable
fun ReviewQueue(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val q = reviewsToCheck()
    if (q.isEmpty()) return
    var backing by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    fun decide(rid: String, ok: Boolean, n: String, soft: Boolean) = scope.launch {
        val r = st.io { Net.post("/api/drill/review/$rid", JSONObject().put("ok", ok).put("note", n)) }.getOrNull()
        if (r?.ok == true) { backing = ""; note = ""; st.sync(); st.snack.showSnackbar(T[if (soft) (if (ok) "s.r22.seenDone" else "s.r22.replied") else if (ok) "s.r22.okDone" else "s.r22.backDone"]) }
        else st.snack.showSnackbar((r?.err() ?: T["srv.off"]))
    }
    Panel {
        PanelTitle(T["s.r22.qT"], Icons.Outlined.RateReview)
        Text(T["s.r22.qH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        q.take(30).forEachIndexed { i, r ->
            if (i > 0) HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 6.dp))
            val who = Repo.user(r.optString("uid"))?.optString("display").orEmpty()
            val d = Repo.list("drills").firstOrNull { it.optString("id") == r.optString("drill") }
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(who, 26.dp); Spacer(Modifier.width(8.dp))
                    Column { Text(who, style = MaterialTheme.typography.labelLarge.copy(textDirection = Auto), color = k.text)
                        Text(d?.optString("title").orEmpty(), style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted) }
                }
                Text(r.optString("q"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
                Text(r.optString("a"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text,
                    modifier = Modifier.fillMaxWidth().padding(start = 0.dp).let { m -> m })
                val soft = r.optInt("soft") == 1
                if (soft) Text(T["s.r22.softT"], style = MaterialTheme.typography.bodySmall, color = k.ok)
                if (backing == r.optString("id")) {
                    OutlinedTextField(note, { note = it.take(500) }, colors = fieldColors(), label = { Text(T[if (soft) "s.r22.replyL" else "s.r22.noteL"]) }, minLines = 2, modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KButton({ decide(r.optString("id"), false, note.trim(), soft) }, blank = note.isBlank()) { Icon(if (soft) Icons.Outlined.Chat else Icons.Outlined.Undo, null); Spacer(Modifier.width(6.dp)); Text(T[if (soft) "s.r22.reply" else "s.r22.back"]) }
                        TextButton({ backing = ""; note = "" }) { Text(T["cancel"]) }
                    }
                } else if (soft) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KButton({ backing = r.optString("id"); note = "" }) { Icon(Icons.Outlined.Chat, null); Spacer(Modifier.width(6.dp)); Text(T["s.r22.reply"]) }
                    KOutlined({ decide(r.optString("id"), true, "", true) }) { Icon(Icons.Outlined.Check, null); Spacer(Modifier.width(6.dp)); Text(T["s.r22.seen"]) }
                } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KButton({ decide(r.optString("id"), true, "", false) }) { Icon(Icons.Outlined.Check, null); Spacer(Modifier.width(6.dp)); Text(T["s.r22.ok"]) }
                    KOutlined({ backing = r.optString("id"); note = "" }) { Icon(Icons.Outlined.Undo, null); Spacer(Modifier.width(6.dp)); Text(T["s.r22.back"]) }
                }
            }
        }
    }
}

/** Who may give practice: the whole organization for builders and managers of it, otherwise one's own units. */
fun canAssign(): Boolean = Repo.isAdmin() || Repo.can("curate") || Repo.can("edit_all") || Repo.can("manage_users")

/** On a practice set: give it to a person, a unit or a job, and see who has it now. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignPanel(st: AppState, did: String) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf((Repo.assignSeed == did).also { if (it) Repo.assignSeed = null }) }
    var kind by remember { mutableStateOf("user") }
    var target by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }
    val now = Repo.list("dassign").filter { it.optString("drill") == did }
    if (!open) { KOutlined({ open = true }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Assignment, null); Spacer(Modifier.width(6.dp)); Text(T["s.r22.as"]) }; return }
    fun label(a: JSONObject) = when (a.optString("kind")) {
        "user" -> Repo.user(a.optString("target"))?.optString("display").orEmpty()
        "unit" -> Repo.list("units").firstOrNull { it.optString("id") == a.optString("target") }?.let { Repo.name(it, T.lang) }.orEmpty()
        else -> Jobs.name(a.optString("target"))
    }
    Panel {
        PanelTitle(T["s.r22.asT"], Icons.Outlined.Assignment)
        Text(T["s.r22.asH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        Spacer(Modifier.size(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("user" to Icons.Outlined.Person, "unit" to Icons.Outlined.AccountTree, "job" to Icons.Outlined.Badge).forEach { (x, ic) ->
                KChip(T["s.r22.k.$x"], kind == x, icon = ic) { kind = x; target = ""; filter = "" } }
        }
        val options: List<Pair<String, String>> = when (kind) {
            "user" -> Repo.list("users").filter { !it.optBoolean("blocked") && (it.optJSONArray("units")?.length() ?: 0) > 0 }.map { it.optString("id") to it.optString("display") }
            "unit" -> Repo.list("units").map { it.optString("id") to Repo.name(it, T.lang) }
            else -> Repo.list("users").mapNotNull { it.optString("job").takeIf { j -> j.isNotEmpty() } }.distinct().map { it to Jobs.name(it) }
        }.sortedBy { it.second }
        if (kind == "unit") Text(T["s.r22.k.unitH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        if (kind == "job") Text(T["s.r22.k.jobH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        if (options.size > 8) OutlinedTextField(filter, { filter = it }, colors = fieldColors(), label = { Text(T["search"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
        Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
            options.filter { filter.isBlank() || it.second.contains(filter.trim(), true) }.forEach { (id, name) ->
                Row(Modifier.fillMaxWidth().clickable { target = id }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.RadioButton(target == id, { target = id })
                    Text(name, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KButton({
                scope.launch {
                    val r = st.io { Net.post("/api/drill/$did/assign", JSONObject().put("kind", kind).put("target", target)) }.getOrNull()
                    if (r?.ok == true) { val n = r.json?.optInt("n") ?: 0; target = ""; st.sync(); st.snack.showSnackbar(if (n == 1) T["s.r22.asDone1"] else T["s.r22.asDone", "n" to n]) }
                    else st.snack.showSnackbar((r?.err() ?: T["srv.off"]))
                }
            }, enabled = target.isNotEmpty()) { Text(T["s.r22.asAdd"]) }
            TextButton({ open = false }) { Text(T["cancel"]) }
        }
        Text(T["s.r22.asNow"], style = MaterialTheme.typography.titleSmall, color = k.text, modifier = Modifier.padding(top = 10.dp))
        if (now.isEmpty()) Text(T["s.r22.asNone"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        now.forEach { a ->
            val ppl = reach(a); val ok = ppl.count { passed(it.optString("id"), did) }
            val self = ppl.count { passed(it.optString("id"), did) && Repo.D.optJSONObject("drillres")?.optJSONObject(it.optString("id"))?.optJSONObject(did)?.optInt("self") == 1 }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label(a), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
                    Text(T["s.r22.reach", "a" to ok, "b" to ppl.size] + (if (self > 0) " · " + T["s.r22.self", "n" to self] else ""), style = MaterialTheme.typography.bodySmall, color = k.muted)
                }
                TextButton({ scope.launch {
                    val r = st.io { Net.post("/api/drill/assign/${a.optString("id")}/delete", JSONObject()) }.getOrNull()
                    if (r?.ok == true) st.sync() else st.snack.showSnackbar((r?.err() ?: T["srv.off"]))
                } }) { Icon(Icons.Outlined.Close, null); Text(T["s.r22.rm"]) }
            }
        }
    }
}
