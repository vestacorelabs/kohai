package labs.vestacore.kohai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.ForwardToInbox
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/*
 * Handling a review from the app: the site's review window (template.html: revPanel, revLine, revModal, revClose,
 * revSend; qa_block.js for a report about the whole guide; practice_block.js for a post limited to chosen units).
 * A line opens in its place (a text field inside a window never settles in the screen tests, so forms are inline).
 * What is saved is what the site saves: the review's state, who handled it, the note, the writer's notification
 * and the line in the log.
 */

private fun openRevs(): List<JSONObject> = Repo.list("reviews").filter { it.optString("st") == "open" && Repo.post(it.optString("post")) != null && !Repo.trashed(it.optString("post")) }

private fun revWhere(p: JSONObject): String = when {
    p.optBoolean("public") -> T["s.rev.wPub"]
    p.optString("vis") == "unit" -> T["s.rev.wUnit", "u" to Repo.unitName(p.optString("unit"), T.lang)]
    p.optString("vis") == "units" -> (p.optJSONArray("units")?.let { a -> (0 until a.length()).map { Repo.unitName(a.optString(it), T.lang) } } ?: emptyList())
        .filter { it.isNotEmpty() }.let { ns -> if (ns.size > 2) T["s.r10.v.units", "a" to ns.take(2).joinToString(", "), "n" to ns.size - 2] else ns.joinToString(", ").ifEmpty { "?" } }
    else -> T["s.rev.wOrg"]
}


/** The review, changed and kept: its state, the log line, and for "send" the note in the writer's notifications. */
private fun saveReview(r: JSONObject, p: JSONObject, st: String, note: String): Res {
    val me = Repo.meUser()?.optString("display") ?: ""
    val keys = if (st == "sent") listOf("reviews", "inbox", "audit") else listOf("reviews", "audit")
    return Repo.edit(keys) { x ->
        val all = x.optJSONArray("reviews") ?: JSONArray()
        for (i in 0 until all.length()) all.optJSONObject(i)?.takeIf { it.optString("id") == r.optString("id") }?.let {
            it.put("st", st).put("who", me); if (st == "ok") it.put("note2", note) }
        x.put("reviews", all)
        if (st == "sent") {
            val box = x.optJSONObject("inbox") ?: JSONObject()
            val l = JSONArray().put(JSONObject().put("at", System.currentTimeMillis()).put("kind", "rev").put("x", p.optString("title")).put("note", note).put("by", me))
            box.optJSONArray(p.optString("by"))?.let { o -> for (i in 0 until o.length()) l.put(o.opt(i)) }
            box.put(p.optString("by"), l); x.put("inbox", box)
        }
        val log = x.optJSONArray("audit") ?: JSONArray()
        val vars = JSONObject().put("x", p.optString("title")); if (st == "sent") vars.put("n", p.optString("by"))
        log.put(JSONObject().put("ts", System.currentTimeMillis()).put("actor", me).put("key", if (st == "sent") "ev.revSent" else "ev.revOk").put("vars", vars))
        x.put("audit", log)
    }
}

/** The posts that wait for a check, each one handled in its place, and the last three that were handled. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OvReviews(st: AppState) {
    if (!(Repo.isAdmin() || Repo.can("edit_all"))) return
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val open = openRevs()
    val done = Repo.list("reviews").filter { it.optString("st") != "open" }.take(3)
    var at by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var need by remember { mutableStateOf(false) }
    @Composable fun Fact(label: String, body: @Composable () -> Unit) = Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = k.muted); body() }
    @Composable fun Line(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
    Panel {
        PanelTitle(T["s.ov.review"] + (if (open.isNotEmpty()) " (${open.size})" else ""), Icons.Outlined.FactCheck)
        if (open.isEmpty()) Text(T["s.rev.empty"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        open.forEachIndexed { i, r ->
            val p = Repo.post(r.optString("post")) ?: return@forEachIndexed
            val report = r.optString("kind") == "report"
            val rule = r.optString("rule")
            val on = at == r.optString("id")
            val by = Repo.shownName(p.optString("by"))
            if (i > 0) HorizontalDivider(color = k.line)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).clickable { at = if (on) "" else r.optString("id"); note = ""; need = false }.padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(if (report) Icons.Outlined.Flag else Icons.Outlined.Shield, null, tint = k.warn, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(T[if (report) "s.rev.old" else "s.rev.flag"], style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = k.warn)
                    Text(p.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto, fontWeight = FontWeight.Medium), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(listOf(if (report) T["s.rev.byRep", "n" to Repo.shownName(r.optString("from"))] else T["s.chk.$rule.t"], r.optString("at")).filter { it.isNotEmpty() }.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted)
                }
                Icon(if (on) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = k.muted)
            }
            if (on) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).background(k.surface2).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(T["s.rev.postMeta", "a" to by, "d" to Repo.dshow(p.optString("d")), "w" to revWhere(p)], style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted)
                Fact(T["s.rev.what"]) {
                    if (report) {
                        val n = r.optInt("step"); val step = p.optJSONArray("steps")?.optJSONArray(n - 1)?.optString(1).orEmpty()
                        Line(if (n == 0) T["s.qa.repAll"] else T["s.rev.stepN", "n" to n] + (if (step.isNotEmpty()) ": $step" else ""))
                        if (r.optString("note").isNotEmpty()) Line(r.optString("note"))
                    } else {
                        Text(T["s.chk.$rule.t"], style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                        val ctx = r.optString("ctx"); val hit = r.optString("hit"); val j = ctx.indexOf(hit)
                        if (ctx.isNotEmpty()) Text(buildAnnotatedString {
                            if (j < 0 || hit.isEmpty()) append(ctx) else { append(ctx.substring(0, j)); withStyle(SpanStyle(background = k.warnBg, color = k.warn, fontWeight = FontWeight.SemiBold)) { append(hit) }; append(ctx.substring(j + hit.length)) }
                        }, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
                    }
                }
                Fact(T["s.rev.why"]) { Line(if (report) T["s.rev.whyOld"] else if (p.optBoolean("public")) T["s.chk.$rule", "v" to r.optString("hit"), "x" to r.optString("x")] else T["s.rev.whyIn", "v" to r.optString("hit")]) }
                Fact(T["s.rev.who"]) { Line(if (report) T["s.rev.whoRep", "n" to Repo.shownName(r.optString("from")), "a" to by] else T["s.rev.whoFlag", "a" to by]) }
                Fact(T["s.rev.when"]) { Text(r.optString("at"), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = k.numFont), color = k.text) }
                OutlinedTextField(note, { note = it.take(600); need = false }, colors = fieldColors(), label = { Text(T["s.rev.noteL"]) }, placeholder = { Text(T["s.rev.noteP"]) },
                    isError = need, supportingText = if (need) ({ Text(T["s.rev.needNote"]) }) else null, minLines = 2, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                fun send(state: String, said: String) = scope.launch {
                    val text = note.trim()
                    val res = st.io { saveReview(r, p, state, text) }.getOrNull(); st.changed()
                    if (res?.ok == true) { at = ""; note = ""; st.snack.showSnackbar(said) }
                    else st.snack.showSnackbar(T["err", "e" to (res?.err() ?: T["srv.off"])])
                }
                FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    KOutlined({ st.go(Screen.Post(p.optString("id"))) }) { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.rev.open"]) }
                    if (Repo.canEditPost(p)) KOutlined({ st.go(Screen.Page("edit", p.optString("id"))) }) { Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.rev.edit"]) }
                    KOutlined({ if (note.isBlank()) need = true else send("sent", T["s.rev.sentT", "a" to by]) }) {
                        Icon(Icons.Outlined.ForwardToInbox, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.rev.send", "a" to by]) }
                    KButton({ send("ok", T["s.rev.okT"]) }) { Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.rev.ok"]) }
                }
            }
        }
        if (done.isNotEmpty()) {
            Text(T["s.rev.doneT"], style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = k.muted, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
            done.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (r.optString("st") == "ok") Icons.Outlined.CheckCircle else Icons.Outlined.ForwardToInbox, null, tint = k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(Repo.post(r.optString("post"))?.optString("title").orEmpty(), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(T[if (r.optString("st") == "ok") "s.rev.stOk" else "s.rev.stSent", "n" to Repo.shownName(r.optString("who"))], style = MaterialTheme.typography.bodySmall, color = k.muted)
                    }
                }
            }
        }
    }
}
