package org.vestacorelabs.kohai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/*
 * Editing and deleting a post, for its writer and for editors, as on the site: the title, the text (a guide: a line per
 * step; the details, warnings and photos of a step stay with it while the number of steps stays), tags, and for an issue
 * whether it is solved and the fix. Deleting moves the post to the trash for 30 days, with a reason when it is not yours.
 */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostEditPage(st: AppState, id: String) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val p = Repo.post(id) ?: run { Centered { Text(T["post.gone"]) }; return }
    val type = p.optString("type")
    val steps0 = p.optJSONArray("steps")
    var title by remember(id) { mutableStateOf(p.optString("title")) }
    // a guide is edited as the text it can be written as, with the same keywords as a new post
    var body by remember(id) { mutableStateOf(if (type == "guide") Guide.text(p) else p.optString("body")) }
    var stepPhotos by remember(id) { mutableStateOf((0 until (steps0?.length() ?: 0)).associateWith { Repo.stepPics(id, it) }.filterValues { it.isNotEmpty() }) }
    var tags by remember(id) { mutableStateOf(p.optJSONArray("tags")?.let { a -> (0 until a.length()).joinToString(", ") { a.optString(it) } } ?: "") }
    var fixed by remember(id) { mutableStateOf(p.optBoolean("fixed")) }
    var fix by remember(id) { mutableStateOf(p.optString("fix")) }
    val media = remember(id) { MediaState().apply {
        p.optJSONArray("pics")?.let { a -> pics = (0 until a.length()).map { a.optString(it) }.filter { it.isNotEmpty() } }
        p.optJSONArray("vids")?.let { a -> vids = (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
        p.optJSONArray("links")?.let { a -> links = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { it.optString("t") to it.optString("u") } }
    } }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val start = remember(id) { listOf(title, body, tags, fixed.toString(), fix, stepPhotos.toString(), media.pics.toString(), media.vids.toString(), media.links.toString()) }
    LeaveGuard(st) { listOf(title, body, tags, fixed.toString(), fix, stepPhotos.toString(), media.pics.toString(), media.vids.toString(), media.links.toString()) != start }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it.take(200); err = "" }, colors = fieldColors(), label = { Text(T["new.title"]) }, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                OutlinedTextField(body, { body = it; err = "" }, colors = fieldColors(), label = { Text(if (type == "guide") T["new.steps"] else T["s.ed.text"]) }, minLines = if (type == "guide") 8 else 5,
                    modifier = Modifier.fillMaxWidth(), supportingText = { if (type == "guide") Text(T["s.steps.help2"]) }, textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                if (type == "guide") GuideHowTo { body = it }
                // tags as bubbles, as on the site
                TagField(tags, { tags = it.take(400) }, Modifier.fillMaxWidth())
                if (type == "issue") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { KChip(T["s.p.open"], !fixed) { fixed = false }; KChip(T["s.p.fixed"], fixed) { fixed = true } }
                    if (fixed) OutlinedTextField(fix, { fix = it }, colors = fieldColors(), label = { Text(T["s.p.fix"]) }, minLines = 2, modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                }
                if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (type == "guide" && body.isNotBlank()) Panel {
            PanelTitle(T["new.preview"], Icons.Outlined.Visibility)
            GuidePreview(Guide.parse(body), stepPhotos, { i, a -> stepPhotos = stepPhotos + (i to a) }) { m -> scope.launch { st.snack.showSnackbar(m) } }
        }
        PostMedia(media) { m -> scope.launch { st.snack.showSnackbar(m) } }
        KButton({
            if (media.uploading > 0) { err = T["s.vid.wait"]; return@KButton }
            if (title.trim().length < 3) { err = T["s.ed.needTitle"]; return@KButton }
            val g = if (type == "guide") Guide.parse(body) else null
            if (g != null && g.steps.isEmpty()) { err = T["s.ed.noSteps"]; return@KButton }
            busy = true
            scope.launch {
                val r = st.io { Repo.edit(if (g != null) listOf("extra", "stepimg") else listOf("extra")) { x ->
                    val all = x.getJSONArray("extra")
                    for (i in 0 until all.length()) all.optJSONObject(i)?.takeIf { it.optString("id") == id }?.let { q ->
                        q.put("title", title.trim())
                        q.put("tags", JSONArray(tags.split(",", "،").map { it.trim().trimStart('#') }.filter { it.isNotEmpty() }.distinct().take(8)))
                        if (g != null) {
                            // each step keeps its own icon; the text, boxes, when and need come from what was written
                            val old = q.optJSONArray("steps"); val out = Guide.stepsJson(g.steps)
                            for (n in 0 until out.length()) old?.optJSONArray(n)?.optString(0)?.takeIf { it.isNotEmpty() }?.let { out.optJSONArray(n)?.put(0, it) }
                            q.put("steps", out)
                            if (g.whenText.isNotEmpty()) q.put("when", g.whenText) else q.remove("when")
                            if (g.need.isNotEmpty()) q.put("need", JSONArray(g.need)) else q.remove("need")
                        } else q.put("body", body.trim())
                        if (type == "issue") { q.put("fixed", fixed); if (fixed) q.put("fix", fix.trim()) }
                        // photos, videos and links: what is in the form now (removed ones go)
                        listOf("pics", "vids", "links").forEach { q.remove(it) }; media.into(q)
                    }
                    if (g != null) x.put("stepimg", stepImgPart(id, stepPhotos, g.steps.size).let { all -> JSONObject(x.optJSONObject("stepimg")?.toString() ?: "{}").also { cur -> all.optJSONObject(id)?.let { cur.put(id, it) } ?: cur.remove(id) } })
                } }.getOrNull()
                busy = false; st.changed()
                if (r?.ok == true) { st.backSaved(); st.snack.showSnackbar(T["s.ed.saved"]) }
                else err = T["s.ed.blocked", "x" to (r?.err() ?: T["srv.off"])]
            }
        }, Modifier.fillMaxWidth(), enabled = !busy) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["x.save"]) }
        Spacer(Modifier.height(8.dp))
    }
}

/** To the trash: your own post right away; someone else's with a reason the writer receives. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeleteDialog(st: AppState, p: JSONObject, close: () -> Unit, done: () -> Unit) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val mine = Repo.wrote(p)
    var reason by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }; var err by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, containerColor = k.solid,
        title = { Text(T["s.del.title"], color = k.text) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(p.optString("title"), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text)
            Text(T["s.del.lead"], style = MaterialTheme.typography.bodySmall, color = k.muted)
            if (!mine) {
                Text(T["s.del.why"], style = MaterialTheme.typography.labelLarge, color = k.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("old", "dup", "sensitive", "wrong", "other").forEach { r -> KChip(T["s.del.r.$r"], reason == r) { reason = r; err = "" } } }
                OutlinedTextField(note, { note = it.take(500); err = "" }, colors = fieldColors(), label = { Text(T["s.del.note"]) }, placeholder = { Text(T["s.del.noteH"]) }, minLines = 2,
                    modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
            }
            if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
        } },
        confirmButton = { TextButton({
            if (!mine && reason.isEmpty()) { err = T["s.del.needWhy"]; return@TextButton }
            if (!mine && reason == "other" && note.trim().length < 5) { err = T["s.del.needNote"]; return@TextButton }
            scope.launch {
                val id = p.optString("id"); val me = Repo.meUser()?.optString("display") ?: ""
                val r = st.io { Repo.edit(if (mine) listOf("trash") else listOf("trash", "inbox")) { x ->
                    x.getJSONObject("trash").put(id, JSONObject().put("by", me).put("at", System.currentTimeMillis()).put("reason", reason).put("note", note.trim()).put("mine", mine))
                    if (!mine) { val box = x.getJSONObject("inbox"); val l = JSONArray().put(JSONObject().put("at", System.currentTimeMillis()).put("x", p.optString("title")).put("reason", reason).put("note", note.trim()).put("by", me))
                        box.optJSONArray(p.optString("by"))?.let { o -> for (i in 0 until o.length()) l.put(o.opt(i)) }; box.put(p.optString("by"), l) }
                } }.getOrNull()
                st.changed()
                if (r?.ok == true) { done(); st.snack.showSnackbar(T["s.del.done"]) } else err = T["err", "e" to (r?.err() ?: T["srv.off"])]
            }
        }) { Text(T["s.del.go"], color = k.warn) } },
        dismissButton = { TextButton(close) { Text(T["cancel"]) } })
}
