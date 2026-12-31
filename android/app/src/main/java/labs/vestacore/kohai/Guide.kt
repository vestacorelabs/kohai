package labs.vestacore.kohai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

/*
 * Writing a guide in the app the way the site does.
 * 
 * The site lets people write freely and turns keywords into parts of the guide (parseGuide in template.html, v6k).
 * This is the same parser, so a guide written in the app and on the site comes out the same:
 *   "שלב 1:" / "1." / "1)" starts a step; "title: text" splits title and explanation;
 *   "זהירות:" "טיפ:" "הערה:" "תוצאה:" are boxes in the step; "מתי:" and "צריך:" at the top are when to use and the gear.
 * A step is stored as [icon, title, explanation, warning, tip, note, result], as the site stores it.
 */

data class GStep(val title: String, val desc: String, val warn: String = "", val tip: String = "", val note: String = "", val result: String = "")
data class GParsed(val whenText: String, val need: List<String>, val steps: List<GStep>)

object Guide {
    private const val STEP = "(?:שלב|step)"
    private const val WARN = "(?:זהירות|אזהרה|סכנה|שים\\s*לב|warning|caution|danger)"
    private const val TIP = "(?:טיפ|עצה|tip)"
    private const val NOTE = "(?:הערה|מידע|לידיעה|note|info)"
    private const val RESULT = "(?:תוצאה|מה\\s*אמור\\s*לקרות|בדיקה|result|expected|check)"
    private const val NEED = "(?:צריך|נדרש|ציוד|כלים|need|you\\s*need|tools)"
    private const val WHEN = "(?:מתי\\s*משתמשים|מתי|use\\s*when|when)"
    private val I = setOf(RegexOption.IGNORE_CASE)
    private val STEP_RE = Regex("(?:^|\\s)(?:$STEP\\s*(?:\\d{1,2}|[א-ת]{1,2}['׳]?)\\s*[:.)\\-–]?|(?:\\d{1,2}|[א-ת]['׳]?)[.)](?=\\s))", I)
    private val HEAD = Regex("^[ \\t]*($WHEN|$NEED)[ \\t]*:[ \\t]*(.+)$", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
    private val BOXES = listOf("warn" to WARN, "tip" to TIP, "note" to NOTE, "result" to RESULT)
    private val ANY_BOX = BOXES.joinToString("|") { it.second }

    fun parse(text: String): GParsed {
        var s = text.replace("\r", "")
        var whenText = ""; val need = mutableListOf<String>()
        s = HEAD.replace(s) { m ->
            val k = m.groupValues[1].trim(); val v = m.groupValues[2].trim()
            if (Regex("^$WHEN$", I).matches(k)) whenText = v
            else need += v.split(Regex("\\s*[,،]\\s*|\\s+ו(?=\\S)|\\s+and\\s+", I)).map { it.trim() }.filter { it.isNotEmpty() }
            ""
        }
        return GParsed(whenText, need, steps(s))
    }

    private fun steps(text: String): List<GStep> {
        val s = text.trim(); if (s.isEmpty()) return emptyList()
        val marks = mutableListOf<IntRange>()
        STEP_RE.findAll(s).forEach { m ->
            val lead = m.value.length - m.value.trimStart().length
            val at = m.range.first + lead
            val word = Regex("^\\s*$STEP", I).containsMatchIn(m.value)
            val lineStart = at == 0 || s[at - 1] == '\n' || word
            if (lineStart) marks += at until at + m.value.trim().length
        }
        val parts = if (marks.isNotEmpty()) marks.mapIndexed { i, mk -> s.substring(mk.last + 1, if (i + 1 < marks.size) marks[i + 1].first else s.length).trim() }.filter { it.isNotEmpty() }
            else s.split(Regex("\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
        return parts.map { part(it) }
    }

    private fun part(x: String): GStep {
        var body = x; val box = mutableMapOf<String, String>()
        // every box of a kind, not only the first: "זהירות:" and then "אזהרה:" and "סכנה:" are all warnings, joined
        //
        BOXES.forEach { (k, re) ->
            val r = Regex("(?:^|\\s)$re\\s*[:\\-–]\\s*([^\\n]*?)(?=\\s+(?:$ANY_BOX)\\s*[:\\-–]|\\n|$)", I)
            while (true) {
                val m = r.find(body) ?: break
                val v = m.groupValues[1].trim()
                if (v.isNotEmpty()) box[k] = listOfNotNull(box[k]?.takeIf { it.isNotEmpty() }, v).joinToString("\n")
                body = body.replaceRange(m.range, "\n").replace(Regex("\n{2,}"), "\n").trim()
            }
        }
        var title: String; var desc = ""
        val c = Regex("^([^:\\n]{2,60}):\\s*([\\s\\S]+)$").find(body)
        if (c != null) { title = c.groupValues[1].trim(); desc = c.groupValues[2].trim() }
        // a second line is the description, as on the site
        else if ('\n' in body && body.substringBefore('\n').trim().length <= 90) { title = body.substringBefore('\n').trim(); desc = body.substringAfter('\n').trim() }
        else {
            val d = Regex("^(.{2,70}?[.!?])\\s+([\\s\\S]+)$").find(body)
            if (d != null) { title = d.groupValues[1].trimEnd('.', '!', '?'); desc = d.groupValues[2].trim() } else title = body
        }
        title = title.trimEnd('.', ' ', '\n')
        return GStep(title, desc, box["warn"].orEmpty(), box["tip"].orEmpty(), box["note"].orEmpty(), box["result"].orEmpty())
    }

    /** The steps as the site stores them. */
    fun stepsJson(steps: List<GStep>): JSONArray = JSONArray().also { a ->
        steps.forEach { s -> a.put(JSONArray(listOf("task_alt", s.title, s.desc, s.warn, s.tip, s.note, s.result))) }
    }

    /** A stored guide back to the text it can be written as (guideText on the site), for editing. */
    fun text(p: JSONObject): String {
        val en = p.optString("lang") == "en"
        val k = if (en) listOf("Step", "Warning", "Tip", "Note", "Result", "When", "Need") else listOf("שלב", "זהירות", "טיפ", "הערה", "תוצאה", "מתי", "צריך")
        val out = mutableListOf<String>()
        p.optString("when").takeIf { it.isNotEmpty() }?.let { out += "${k[5]}: $it" }
        p.optJSONArray("need")?.takeIf { it.length() > 0 }?.let { a -> out += "${k[6]}: " + (0 until a.length()).joinToString(", ") { a.optString(it) } }
        val st = p.optJSONArray("steps")
        for (i in 0 until (st?.length() ?: 0)) {
            val s = st?.optJSONArray(i) ?: continue
            // the description on its own line, as on the site: after ". " a colon in it split the step again on the next save
            out += "${k[0]} ${i + 1}: ${s.optString(1)}" + (s.optString(2).takeIf { it.isNotEmpty() }?.let { "\n$it" } ?: "")
            listOf(3 to k[1], 4 to k[2], 5 to k[3], 6 to k[4]).forEach { (j, w) -> s.optString(j).takeIf { it.isNotEmpty() }?.let { out += "$w: $it" } }
        }
        return out.joinToString("\n")
    }
}

/** The four kinds of box in a step: icon and colors, the same in the editor's preview and on the post. */
@Composable
fun StepBox(kind: String, text: String) {
    val k = LocalLook.current
    val (icon, ink, bg) = when (kind) {
        // red, as the site draws a warning in a step
        "warn" -> (if (k.dark) Color(0xFFFF8A80) else Color(0xFFC0392B)).let { Triple(Icons.Outlined.Warning, it, it.copy(alpha = .12f)) }
        "result" -> Triple(Icons.Outlined.CheckCircle, k.ok, k.okBg)
        "tip" -> Triple(Icons.Outlined.Lightbulb, k.onTonal, k.tonal)
        else -> Triple(Icons.Outlined.Info, k.text, k.surface2)
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).background(bg).padding(10.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
        Text(text, color = ink, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto))
    }
}

/** "How to write a guide": the keywords and what each one does, an example, and a button that puts the example in. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuideHowTo(use: (String) -> Unit) {
    val k = LocalLook.current
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).background(k.surface2)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(T["s.gw.title"], style = MaterialTheme.typography.titleSmall, color = k.text, modifier = Modifier.weight(1f))
            Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = k.muted)
        }
        if (!open) return@Column
        Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T["s.gw.rules"].split("|").forEach { r ->
                val words = r.substringBefore("=>").split("/").map { it.trim() }.filter { it.isNotEmpty() }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        words.forEach { w ->
                            Text(w, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, textDirection = Auto), color = k.onTonal,
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(k.tonal).padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    Text(r.substringAfter("=>", "").trim(), style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.text)
                }
            }
            Text(T["s.gw.example"], style = MaterialTheme.typography.labelLarge, color = k.text)
            Text(T["s.gw.exampleText"], style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, textDirection = Auto), color = k.text,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).background(k.bg).padding(10.dp))
            KOutlined({ use(T["s.gw.exampleText"]) }) { Icon(Icons.Outlined.ContentPaste, null); Spacer(Modifier.width(6.dp)); Text(T["s.gw.use"]) }
        }
    }
}

/**
 * The guide as it will look once published, built from the text as it is typed, with up to 4 photos for each step.
 * photos: step index -> pictures (an address on the server, or a new picture as a data address).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidePreview(g: GParsed, photos: Map<Int, List<String>>, setPhotos: (Int, List<String>) -> Unit, snack: (String) -> Unit) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    var forStep by remember { mutableStateOf(-1) }
    val shot = remember { File(File(ctx.cacheDir, "photos").apply { mkdirs() }, "step.jpg") }
    fun add(data: String?) { val i = forStep; if (data == null || i < 0) return; val now = photos[i].orEmpty(); if (now.size < 4) setPhotos(i, now + data) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) try { val f = File(File(ctx.cacheDir, "photos").apply { mkdirs() }, "steppick.jpg")
            ctx.contentResolver.openInputStream(u)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }; add(smallJpeg(f)) } catch (_: Exception) {} }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) add(smallJpeg(shot)) }
    fun shoot() = try { camera.launch(FileProvider.getUriForFile(ctx, ctx.packageName + ".files", shot)) } catch (e: Exception) { snack(T["cam.denied"]) }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) shoot() else snack(T["cam.denied"]) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (g.whenText.isNotEmpty()) Text(T["s.gw.when"] + " " + g.whenText, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
        if (g.need.isNotEmpty()) {
            Text(T["s.p.need"], style = MaterialTheme.typography.labelLarge, color = k.text)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                g.need.forEach { Text(it, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.onTonal,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(k.tonal).padding(horizontal = 10.dp, vertical = 4.dp)) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.FormatListNumbered, null, tint = k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            Text(T["s.steps.found", "n" to g.steps.size], style = MaterialTheme.typography.labelLarge, color = k.muted)
        }
        g.steps.forEachIndexed { i, s ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).background(k.surface2).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(24.dp).clip(RoundedCornerShape(50)).background(k.tonal), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = k.onTonal) }
                    Spacer(Modifier.width(8.dp))
                    Text(s.title, style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto, fontWeight = FontWeight.SemiBold), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
                }
                if (s.desc.isNotEmpty()) Text(s.desc, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
                listOf("warn" to s.warn, "tip" to s.tip, "note" to s.note, "result" to s.result).filter { it.second.isNotEmpty() }.forEach { (kind, v) -> StepBox(kind, v) }
                val pics = photos[i].orEmpty()
                pics.forEachIndexed { n, src ->
                    Box { Pic(src)
                        IconButton({ setPhotos(i, pics.filterIndexed { j, _ -> j != n }) }, Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp).clip(RoundedCornerShape(50)).background(Color(0x99000000))) {
                            Icon(Icons.Outlined.Close, T["s.img.remove"], tint = Color.White) }
                    }
                }
                if (pics.size < 4) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton({ forStep = i
                        if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) shoot()
                        else askCamera.launch(android.Manifest.permission.CAMERA) }) { Icon(Icons.Outlined.CameraAlt, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(T["s.npimg.cam"]) }
                    TextButton({ forStep = i; gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(T["s.npimg.gal"]) }
                }
            }
        }
    }
}

/** A picture from the camera or the gallery, smaller and as JPEG (the server re-encodes it again and drops EXIF). */
fun smallJpeg(f: File): String? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, o)
    var s = 1; while (maxOf(o.outWidth, o.outHeight) / (s * 2) >= 1600) s *= 2
    val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    val out = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 82, out)
    "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
} catch (e: Exception) { null }

/** Step photos for a post as the "stepimg" part: only steps that exist, at most 4 each. */
fun stepImgPart(id: String, photos: Map<Int, List<String>>, steps: Int): JSONObject {
    val all = JSONObject((Repo.D.optJSONObject("stepimg") ?: JSONObject()).toString())
    val mine = JSONObject()
    photos.filter { it.key < steps && it.value.isNotEmpty() }.forEach { (i, a) -> mine.put(i.toString(), JSONArray(a.take(4))) }
    if (mine.length() > 0) all.put(id, mine) else all.remove(id)
    return all
}

