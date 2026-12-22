package org.vestacorelabs.kohai

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/*
 * Photos, videos and links of a post, as on the site. Before, a post from the app had one photo and nothing else.
 *   Photos: up to 10, from the camera or several at once from the gallery.
 *   Videos: up to 6. Recorded or picked from the gallery and uploaded at once (POST /api/upload/video, the server
 *     converts it), or a YouTube link (kept by its id only). A post waits until every upload has finished.
 *   Links and sources: up to 10, a name (optional) and a full http(s) address.
 * Stored as the site stores them: pics [address], vids [{k:"f",u,n} | {k:"y",id}], links [{t,u}].
 */

const val MAX_PICS = 10
const val MAX_VIDS = 6
const val MAX_LINKS = 10
private const val VID_MB = 500
private const val VID_MIN = 30

/** The id of a YouTube video from a link to it, or null. */
fun youTubeId(s: String): String? {
    val t = s.trim()
    Regex("(?:youtu\\.be/|youtube\\.com/(?:watch\\?(?:.*&)?v=|shorts/|embed/|live/))([A-Za-z0-9_-]{11})").find(t)?.let { return it.groupValues[1] }
    return t.takeIf { Regex("^[A-Za-z0-9_-]{11}$").matches(it) }
}

class MediaState {
    var pics by mutableStateOf(listOf<String>())
    var vids by mutableStateOf(listOf<JSONObject>())
    var links by mutableStateOf(listOf<Pair<String, String>>())
    var uploading by mutableStateOf(0)       // how many videos are still going up
    var progress by mutableStateOf(0)
}

@OptIn(ExperimentalLayoutApi::class)
/** The name of a YouTube video, from the server (which asks YouTube); empty when it cannot. */
suspend fun ytTitle(id: String): String = withContext(Dispatchers.IO) {
    try { Net.get("/api/yt/title?id=" + java.net.URLEncoder.encode(id, "UTF-8")).json?.takeIf { it.optBoolean("ok") }?.optString("title").orEmpty() }
    catch (e: Exception) { "" }
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun PostMedia(m: MediaState, snack: (String) -> Unit) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val dir = remember { File(ctx.cacheDir, "photos").apply { mkdirs() } }
    val shot = remember { File(dir, "post.jpg") }
    val clip = remember { File(dir, "post.mp4") }
    fun addPics(list: List<String>) {
        val room = MAX_PICS - m.pics.size
        if (room <= 0) { snack(T["s.pic.max", "n" to MAX_PICS]); return }
        m.pics = m.pics + list.take(room)
        if (list.size > room) snack(T["s.pic.max", "n" to MAX_PICS])
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) smallJpeg(shot)?.let { addPics(listOf(it)) } }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PICS)) { uris ->
        val out = uris.mapIndexedNotNull { i, u -> try { val f = File(dir, "pick$i.jpg")
            ctx.contentResolver.openInputStream(u)?.use { s -> f.outputStream().use { o -> s.copyTo(o) } }; smallJpeg(f) } catch (_: Exception) { null } }
        if (uris.isNotEmpty() && out.isEmpty()) snack(T["s.pic.bad"]) else addPics(out)
    }
    fun upload(u: Uri, name0: String) {
        if (m.vids.size >= MAX_VIDS) { snack(T["s.vid.max", "n" to MAX_VIDS]); return }
        var size = -1L; var name = name0
        try { ctx.contentResolver.query(u, null, null, null, null)?.use { c -> if (c.moveToFirst()) {
            c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { size = c.getLong(it) }
            c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = c.getString(it) ?: name } } } } catch (_: Exception) {}
        if (size > VID_MB * 1024L * 1024L) { snack(T["s.vid.big", "mb" to VID_MB]); return }
        m.uploading++; m.progress = 0
        scope.launch {
            val r = withContext(Dispatchers.IO) { try { ctx.contentResolver.openInputStream(u)?.let { s -> Net.uploadVideo(s, size, name) { p -> m.progress = p } } } catch (e: Exception) { null } }
            m.uploading--
            val url = r?.json?.optString("url").orEmpty()
            if (r?.ok == true && url.isNotEmpty()) m.vids = m.vids + JSONObject().put("k", "f").put("u", url).put("n", name.take(120))
            else {
                val e = r?.json?.optString("error").orEmpty()
                snack(when {
                    r == null -> T["s.vid.e.net"]
                    e.isNotEmpty() && T["s.vid.e.$e"] != "s.vid.e.$e" -> T["s.vid.e.$e", "mb" to VID_MB, "min" to VID_MIN]
                    else -> T["s.vid.e.other"]
                })
            }
        }
    }
    val record = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok -> if (ok && clip.length() > 0) upload(Uri.fromFile(clip), "video.mp4") }
    val pickVid = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) upload(u, "video.mp4") }
    // after the person allows the camera, what they pressed goes on by itself
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val askCam = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) pending?.invoke() else snack(T["cam.denied"]); pending = null }
    fun camOk(): Boolean = androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
    var yt by remember { mutableStateOf("") }
    var ytErr by remember { mutableStateOf(false) }
    var lt by remember { mutableStateOf("") }
    var lu by remember { mutableStateOf("") }
    var luErr by remember { mutableStateOf(false) }

    Panel {
        PanelTitle(T["s.r10.s.media"])
        // photos
        Text(T["s.pic.title"], style = MaterialTheme.typography.titleSmall, color = k.text)
        Text(T["s.pic.hint", "n" to MAX_PICS], style = MaterialTheme.typography.bodySmall, color = k.muted)
        m.pics.forEachIndexed { i, src ->
            Box(Modifier.padding(top = 6.dp)) {
                Pic(src)
                IconButton({ m.pics = m.pics.filterIndexed { j, _ -> j != i } }, Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp).clip(RoundedCornerShape(50)).background(Color(0x99000000))) {
                    Icon(Icons.Outlined.Close, T["s.pic.remove"], tint = Color.White) }
            }
        }
        if (m.pics.size < MAX_PICS) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KOutlined({ val go = { try { camera.launch(FileProvider.getUriForFile(ctx, ctx.packageName + ".files", shot)) } catch (e: Exception) { snack(T["cam.denied"]) } }
                if (camOk()) go() else { pending = go; askCam.launch(android.Manifest.permission.CAMERA) } }) { Icon(Icons.Outlined.CameraAlt, null); Spacer(Modifier.width(6.dp)); Text(T["s.pic.cam"]) }
            KOutlined({ gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Icon(Icons.Outlined.PhotoLibrary, null); Spacer(Modifier.width(6.dp)); Text(T["s.pic.gal"]) }
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = k.line)
        // videos
        Text(T["s.vid.title"], style = MaterialTheme.typography.titleSmall, color = k.text)
        Text(T["s.vid.hint", "mb" to VID_MB, "min" to VID_MIN], style = MaterialTheme.typography.bodySmall, color = k.muted)
        m.vids.forEachIndexed { i, v ->
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (v.optString("k") == "y") Icons.Outlined.SmartDisplay else Icons.Outlined.Videocam, null, tint = k.muted); Spacer(Modifier.width(8.dp))
                Text(if (v.optString("k") == "y") v.optString("n").ifEmpty { "YouTube · " + v.optString("id") } else v.optString("n").ifEmpty { T["s.vid.title"] },
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.text, modifier = Modifier.weight(1f))
                TextButton({ m.vids = m.vids.filterIndexed { j, _ -> j != i } }) { Text(T["s.vid.remove"]) }
            }
        }
        if (m.uploading > 0) Column(Modifier.padding(top = 6.dp)) {
            Text(T["s.vid.up", "p" to m.progress], style = MaterialTheme.typography.bodySmall, color = k.muted)
            LinearProgressIndicator(progress = { m.progress / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        }
        if (m.vids.size < MAX_VIDS && m.uploading == 0) {
            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KOutlined({ val go = { try { clip.delete(); record.launch(FileProvider.getUriForFile(ctx, ctx.packageName + ".files", clip)) } catch (e: Exception) { snack(T["cam.denied"]) } }
                    if (camOk()) go() else { pending = go; askCam.launch(android.Manifest.permission.CAMERA) } }) { Icon(Icons.Outlined.Videocam, null); Spacer(Modifier.width(6.dp)); Text(T["s.vid.cam"]) }
                KOutlined({ pickVid.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }) { Icon(Icons.Outlined.VideoLibrary, null); Spacer(Modifier.width(6.dp)); Text(T["s.vid.gal"]) }
            }
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(yt, { yt = it; ytErr = false }, colors = fieldColors(), label = { Text(T["s.vid.yt"]) }, placeholder = { Text(T["s.vid.ytPh"]) }, singleLine = true,
                    isError = ytErr, supportingText = { if (ytErr) Text(T["s.vid.ytBad"]) }, modifier = Modifier.weight(1f),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Uri),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                TextButton(blankGuard(yt.isBlank()) { val id = youTubeId(yt); if (id == null) ytErr = true else {
                    val v = JSONObject().put("k", "y").put("id", id); m.vids = m.vids + v; yt = ""
                    // the video's name instead of its id (a new object, so the list draws again
                    scope.launch { val n = ytTitle(id); if (n.isNotEmpty() && v.optString("n").isEmpty()) m.vids = m.vids.map { if (it === v) JSONObject(v.toString()).put("n", n) else it } } } }) { Text(T["s.vid.add"]) }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = k.line)
        // links and sources
        Text(T["s.lnk.title"], style = MaterialTheme.typography.titleSmall, color = k.text)
        Text(T["s.lnk.hint"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        m.links.forEachIndexed { i, (t, u) ->
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Link, null, tint = k.muted); Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    if (t.isNotEmpty()) Text(t, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.text)
                    Text(u, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr), color = k.muted, maxLines = 1)
                }
                TextButton({ m.links = m.links.filterIndexed { j, _ -> j != i } }) { Text(T["s.vid.remove"]) }
            }
        }
        if (m.links.size < MAX_LINKS) Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedTextField(lt, { lt = it.take(200) }, colors = fieldColors(), label = { Text(T["s.lnk.tPh"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content))
            OutlinedTextField(lu, { lu = it.trim(); luErr = false }, colors = fieldColors(), label = { Text(T["s.lnk.uPh"]) }, singleLine = true, isError = luErr,
                supportingText = { if (luErr) Text(T["s.lnk.bad"]) }, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Uri),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
            KOutlined({ if (!Regex("^https?://[^\\s<>\"'`\\\\]{3,500}$").matches(lu)) luErr = true else { m.links = m.links + (lt.trim() to lu); lt = ""; lu = "" } }, blank = lu.isBlank()) {
                Icon(Icons.Outlined.AddLink, null); Spacer(Modifier.width(6.dp)); Text(T["s.vid.add"]) }
        }
    }
}

/** The photos, videos and links into a post about to be published. */
fun MediaState.into(p: JSONObject) {
    if (pics.isNotEmpty()) p.put("pics", org.json.JSONArray(pics.take(MAX_PICS)))
    if (vids.isNotEmpty()) p.put("vids", org.json.JSONArray(vids.take(MAX_VIDS)))
    if (links.isNotEmpty()) p.put("links", org.json.JSONArray(links.take(MAX_LINKS).map { (t, u) -> JSONObject().put("t", t).put("u", u) }))
}
