package org.vestacorelabs.kohai

import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

/*
 * The parts of the site's new-post form that the app's form did not have (setup_block.js: r21Import; practice_block.js:
 * visFix, r10Aud; template.html: chkHtml, pickFile, typeFields): a Word document or a PDF into the form, who will
 * read the post with how many they are, the PDF of a "file" post, and the content check as a part of its own.
 */

/** A file a post carries (the site's NP.file): its name, its size, and the file itself as a data address. */
class PickedFile(val name: String, val size: Long, val data: String)

/** The site's fsize: "1.4 MB", "230 KB". */
fun fsize(n: Long): String = if (n > 1048576) String.format(java.util.Locale.US, "%.1f MB", n / 1048576.0) else maxOf(1, Math.round(n / 1024.0)).toString() + " KB"

/** The site's visNum: "1 person", "6 people". */
fun peopleCount(n: Int): String = if (n == 1) T["s.vis2.n1"] else T["s.vis2.n", "n" to n]

private fun nameOf(ctx: android.content.Context, u: Uri): String = try {
    ctx.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } } catch (e: Exception) { null } ?: (u.lastPathSegment ?: "file")

/** "Import a document": a Word file becomes the draft of a guide (the server reads it), a PDF becomes the file of a "file" post. */
@Composable
fun ImportBox(st: AppState, fileAllowed: Boolean, onGuide: (title: String, body: String) -> Unit, onPdf: (PickedFile) -> Unit) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val name = nameOf(ctx, uri)
            val bytes = st.io { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            when {
                bytes == null -> st.snack.showSnackbar(T["s.imp.bad"])
                bytes.size > 15 * 1048576 -> st.snack.showSnackbar(T["s.imp.big"])
                name.endsWith(".pdf", true) || String(bytes, 0, minOf(5, bytes.size), Charsets.ISO_8859_1) == "%PDF-" -> {
                    if (!fileAllowed) st.snack.showSnackbar(T["s.imp.bad"])
                    else { onPdf(PickedFile(name, bytes.size.toLong(), "data:application/pdf;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP))); st.snack.showSnackbar(T["s.imp.done"]) }
                }
                else -> {
                    val r = st.io { Net.raw("/api/import/doc", bytes, mapOf("X-Name" to java.net.URLEncoder.encode(name, "UTF-8").replace("+", "%20"))) }.getOrNull()
                    val j = r?.json
                    if (r?.ok != true || j?.optBoolean("ok") != true) st.snack.showSnackbar(T[if (j?.optString("error") == "import:size") "s.imp.big" else "s.imp.bad"])
                    else { onGuide(j.optString("title"), listOf(j.optString("lead"), j.optString("text")).filter { it.isNotEmpty() }.joinToString("\n\n")); st.snack.showSnackbar(T["s.imp.done"]) }
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).border(1.dp, k.line, RoundedCornerShape(k.rs)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        KOutlined({ pick.launch(arrayOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/pdf")) }) {
            Icon(Icons.Outlined.UploadFile, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.imp.btn"]) }
        Text(T["s.imp.h"], style = MaterialTheme.typography.bodySmall, color = k.muted)
    }
}

/** The PDF of a "file" post: choosing it, and once chosen its name and size with "Replace". */
@Composable
fun FilePick(st: AppState, file: PickedFile?, err: String?, set: (PickedFile) -> Unit) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val max = 20
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val name = nameOf(ctx, uri)
            val bytes = st.io { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            when {
                bytes == null || String(bytes, 0, minOf(5, bytes.size), Charsets.ISO_8859_1) != "%PDF-" -> st.snack.showSnackbar(T["s.nf.onlyPdf"])
                bytes.size > max * 1048576 -> st.snack.showSnackbar(T["s.nf.tooBig", "n" to max])
                else -> set(PickedFile(name, bytes.size.toLong(), "data:application/pdf;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)))
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(T["s.nf.file"], style = MaterialTheme.typography.labelLarge, color = k.text)
        if (file != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PictureAsPdf, null, tint = k.primary); Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr), color = k.text, maxLines = 1)
                Text(fsize(file.size), style = MaterialTheme.typography.bodySmall, color = k.muted) }
            KOutlined({ pick.launch(arrayOf("application/pdf")) }) { Text(T["s.nf.replace"]) }
        } else {
            KOutlined({ pick.launch(arrayOf("application/pdf")) }) { Icon(Icons.Outlined.UploadFile, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.nf.pickPdf"]) }
            Text(T["s.nf.pdfH", "n" to max], style = MaterialTheme.typography.bodySmall, color = k.muted)
        }
        if (!err.isNullOrEmpty()) Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

/** How many people could read a post with these readers (the site's r10Aud). */
fun readersOf(vis: String, units: List<String>): Int {
    val u = Repo.meUser() ?: return 0
    val p = JSONObject().put("vis", vis).put("units", org.json.JSONArray(units)).put("unit", unitsOf(u).firstOrNull().orEmpty()).put("by", u.optString("display"))
    return audience(p).size
}

/** May I limit a post to units I choose (the site's canPick). */
fun canPickUnits(): Boolean = Repo.isAdmin() || Repo.can("edit_all") || Repo.can("curate") || Repo.can("manage_users")

/**
 * "Who reads it", as the site's form: the whole organization, only my unit (when that is fewer people), or units I
 * choose (editors and managers), each with how many people that is, why to choose it, and the total.
 */
@Composable
fun WhoReads(vis: String, units: List<String>, err: String?, set: (String, List<String>) -> Unit) {
    val k = LocalLook.current
    val me = Repo.meUser() ?: return
    val org = Repo.orgName(T.lang)
    val all = flatUnits()
    val mine = unitsOf(me).firstOrNull()?.let { id -> Repo.units().firstOrNull { it.optString("id") == id } }
    val ao = readersOf("org", emptyList())
    Text(T["s.r10.s.who"], style = MaterialTheme.typography.titleSmall, color = k.text)
    Spacer(Modifier.size(8.dp))
    if (all.size < 2) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.Business, null, tint = k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
            Text(T["s.vis2.single", "org" to org, "n" to peopleCount(ao)], style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text) }
        return
    }
    val au = if (mine != null) readersOf("unit", emptyList()) else 0
    val sameUnit = mine == null || au >= ao
    val canPick = canPickUnits()
    @Composable fun Opt(key: String, icon: ImageVector, title: String, sub: String) {
        val on = vis == key
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(k.rs)).background(if (on) k.tonal else k.surface2)
            .border(if (on) 2.dp else 1.dp, if (on) k.primary else k.line, RoundedCornerShape(k.rs)).clickable { set(key, units) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (on) k.onTonal else k.muted); Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal), color = if (on) k.onTonal else k.text)
                if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = if (on) k.onTonal else k.muted)
            }
        }
    }
    Opt("org", Icons.Outlined.Business, T["s.r10.v.org", "org" to org], peopleCount(ao))
    if (!sameUnit && mine != null) Opt("unit", Icons.Outlined.Groups, T["s.r10.v.unit", "u" to Repo.name(mine, T.lang)], peopleCount(au))
    if (canPick) Opt("units", Icons.Outlined.AccountTree, T["s.r10.v.pick"], T["s.r10.v.pickS"])
    if (vis == "units") {
        val users = Repo.list("users").filter { !it.optBoolean("blocked") && it.optInt("blocked") != 1 && !it.optBoolean("del") }
        all.forEach { (x, depth) ->
            val id = x.optString("id"); val on = id in units
            val n = users.count { y -> unitsOf(y).any { isUnder(it, id) } }
            Row(Modifier.fillMaxWidth().padding(start = (depth * 18).dp).clip(RoundedCornerShape(k.rs)).clickable { set("units", if (on) units - id else units + id) }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(on, { set("units", if (on) units - id else units + id) }, colors = CheckboxDefaults.colors(checkedColor = k.primary, checkmarkColor = k.onPrimary, uncheckedColor = k.muted))
                Text(Repo.name(x, T.lang), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
                Text(peopleCount(n), style = MaterialTheme.typography.bodySmall, color = k.muted)
            }
        }
    }
    val why = when (vis) { "units" -> T["s.r10.v.whyPick"]; "unit" -> T["s.r10.v.whyUnit", "u" to (mine?.let { Repo.name(it, T.lang) } ?: "")]; else -> T["s.r10.v.whyOrg"] }
    if (why.isNotEmpty()) Text(why, style = MaterialTheme.typography.bodySmall, color = k.muted, modifier = Modifier.padding(top = 2.dp))
    val aud = when (vis) { "units" -> readersOf("units", units); "unit" -> au; else -> ao }
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Visibility, null, tint = k.muted, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
        Text(T["s.r10.v.sum", "n" to peopleCount(aud)], style = MaterialTheme.typography.bodySmall, color = k.text) }
    if (!err.isNullOrEmpty()) Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
}

/** "Check and publish": what the content check found in what was written, or that it found nothing. */
@Composable
fun CheckPanel(hits: List<Check.Hit>, err: String?, title: String = T["s.r10.s.check"]) {
    val k = LocalLook.current
    Text(title, style = MaterialTheme.typography.titleSmall, color = k.text)
    Spacer(Modifier.size(8.dp))
    if (hits.isEmpty()) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).background(k.okBg).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.VerifiedUser, null, tint = k.ok, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
        Text(T["s.new.ok"], style = MaterialTheme.typography.bodyMedium, color = k.ok) }
    else {
        val n = hits.groupingBy { it.level }.eachCount()
        Text(listOfNotNull(n["block"]?.let { T["s.chk.sumBlock", "n" to it] }, n["warn"]?.let { T["s.chk.sumWarn", "n" to it] }, n["info"]?.let { T["s.chk.sumInfo", "n" to it] }).joinToString(" · "),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (n["block"] != null) k.warn else k.text)
        hits.forEach { h ->
            val bad = h.level != "info"
            Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(k.rs)).background(if (bad) k.warnBg else k.surface2).padding(10.dp), verticalAlignment = Alignment.Top) {
                Icon(when (h.level) { "block" -> Icons.Outlined.Block; "warn" -> Icons.Outlined.Warning; else -> Icons.Outlined.Info }, null, tint = if (bad) k.warn else k.muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(T["s.${h.key}.t"], style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = if (bad) k.warn else k.text)
                    Text(T.fill("s.${h.key}", h.vars), style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.text)
                }
            }
        }
        if (n["block"] != null) Text(T["s.chk.blocked"], style = MaterialTheme.typography.bodySmall, color = k.muted, modifier = Modifier.padding(top = 8.dp))
    }
    if (!err.isNullOrEmpty()) Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp))
}
