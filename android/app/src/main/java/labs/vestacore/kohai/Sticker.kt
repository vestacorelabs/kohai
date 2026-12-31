package labs.vestacore.kohai

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/*
 * QR stickers for equipment, as on the site (qwSvg in the client): the post, the organization's logo above the code and,
 * if wanted, small in its middle, a line under the code, and the post's name. Printed at the chosen width or shared as a picture.
 */

private val KINDS = setOf("guide", "issue", "file")

private fun wrap(s: String, max: Int): List<String> {
    val out = ArrayList<String>(); var c = ""
    for (x in s.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }) { if (c.isNotEmpty() && (c + " " + x).length > max) { out.add(c); c = x } else c = if (c.isEmpty()) x else "$c $x" }
    if (c.isNotEmpty()) out.add(c)
    return out
}

/** Up to two lines of about the same length, so a short word is not left alone on the second (r9Bal on the site). */
fun stickerLines(s: String, max: Int): List<String> {
    val l = wrap(s, max)
    if (l.size != 2) return l.take(2)
    val w = (l[0] + " " + l[1]).split(" "); var best = l; var d = Math.abs(l[0].length - l[1].length)
    for (k in 1 until w.size) { val x = w.take(k).joinToString(" "); val y = w.drop(k).joinToString(" ")
        if (x.length <= max && y.length <= max && Math.abs(x.length - y.length) < d) { d = Math.abs(x.length - y.length); best = listOf(x, y) } }
    return best
}

/**
 * The sticker as a picture, 1200 points wide (the site draws 600; doubled for print), in the site's centered layout.
 * thermal: for a thermal printer (203 dots an inch, black or nothing): bigger, bold, black text, as the site does (LB.th).
 */
fun stickerBitmap(link: String, title: String, titleRtl: Boolean, caption: String, logo: Bitmap?, mid: Boolean, thermal: Boolean = false): Bitmap? = try {
    val f = 2f; val w = 600f; val pad = 36f; val qs = w - 2 * pad
    val top = if (logo != null) 150f else 40f
    val cs = if (thermal) 40f else 34f; val cl = if (thermal) 50f else 44f; val ts = if (thermal) 34f else 25f; val tl = if (thermal) 42f else 34f
    val capL = stickerLines(caption, if (thermal) 22 else 26); val titL = stickerLines(title, if (thermal) 26 else 36)
    val ty = top + qs + (if (thermal) 62f else 58f)
    val h = ty + capL.size * cl + titL.size * tl + 24f
    val navy = if (thermal) 0xFF000000.toInt() else 0xFF0E2A47.toInt()
    val out = Bitmap.createBitmap((w * f).toInt(), (h * f).toInt(), Bitmap.Config.ARGB_8888)
    val c = Canvas(out); c.scale(f, f)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = 0xFFFFFFFF.toInt(); c.drawRoundRect(RectF(2f, 2f, w - 2, h - 2), 28f, 28f, p)
    p.style = Paint.Style.STROKE; p.strokeWidth = if (thermal) 6f else 4f; p.color = navy; c.drawRoundRect(RectF(3f, 3f, w - 3, h - 3), 28f, 28f, p)
    p.style = Paint.Style.FILL
    fun fit(b: Bitmap, box: RectF) {
        val s = minOf(box.width() / b.width, box.height() / b.height); val bw = b.width * s; val bh = b.height * s
        c.drawBitmap(b, null, RectF(box.centerX() - bw / 2, box.centerY() - bh / 2, box.centerX() + bw / 2, box.centerY() + bh / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    }
    if (logo != null) fit(logo, RectF(pad, 28f, w - pad, 128f))
    // level H: about 30% of the code can be covered or damaged and it still reads
    val m = QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H, EncodeHintType.MARGIN to 0))
    val cell = qs / m.width
    p.isAntiAlias = false; p.color = if (thermal) 0xFF000000.toInt() else 0xFF0A0E14.toInt()
    for (y in 0 until m.height) for (x in 0 until m.width) if (m.get(x, y)) c.drawRect(pad + x * cell, top + y * cell, pad + (x + 1) * cell + .05f, top + (y + 1) * cell + .05f, p)
    p.isAntiAlias = true
    if (logo != null && mid) {
        val b = Math.round(qs * .22f).toFloat(); val x = w / 2 - b / 2; val y = top + qs / 2 - b / 2
        p.color = 0xFFFFFFFF.toInt(); c.drawRoundRect(RectF(x, y, x + b, y + b), 14f, 14f, p)
        fit(logo, RectF(x + 8, y + 8, x + b - 8, y + b - 8))
    }
    p.textAlign = Paint.Align.CENTER
    fun line(text: String, y: Float, size: Float, bold: Boolean, color: Int) {
        p.typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL); p.color = color; p.textSize = size
        while (p.measureText(text) > w - 2 * pad + 20 && p.textSize > 14f) p.textSize -= 1f   // a very long word still stays inside
        c.drawText(text, w / 2, y, p)
    }
    capL.forEachIndexed { i, t -> line(t, ty + i * cl, cs, true, navy) }
    val mark = if (titleRtl) "\u200F" else "\u200E"
    titL.forEachIndexed { i, t -> line(mark + t, ty + capL.size * cl + 10 + i * tl, ts, thermal, if (thermal) 0xFF000000.toInt() else 0xFF3D5876.toInt()) }
    out
} catch (e: Exception) { null }

/** One page with the sticker at the top, at the width asked for in millimeters (or as wide as the page allows). */
class StickerPrint(val ctx: Context, val bmp: Bitmap, val name: String, val mm: Int) : PrintDocumentAdapter() {
    private var attrs: PrintAttributes? = null
    override fun onLayout(old: PrintAttributes?, new: PrintAttributes, cancel: CancellationSignal?, cb: LayoutResultCallback, extras: Bundle?) {
        attrs = new
        if (cancel?.isCanceled == true) { cb.onLayoutCancelled(); return }
        cb.onLayoutFinished(PrintDocumentInfo.Builder(name).setContentType(PrintDocumentInfo.CONTENT_TYPE_PHOTO).setPageCount(1).build(), new != old)
    }
    override fun onWrite(pages: Array<out PageRange>?, dest: ParcelFileDescriptor, cancel: CancellationSignal?, cb: WriteResultCallback) {
        try { FileOutputStream(dest.fileDescriptor).use { stickerPdf(ctx, bmp, attrs ?: return cb.onWriteFailed(null), mm, it) }; cb.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) }
        catch (e: Exception) { cb.onWriteFailed(e.message) }
    }
}

/** Where the sticker goes on the page: at the top of the printable area, centered, at the width asked for or as wide as the page allows. */
fun stickerPlace(box: RectF, bw: Int, bh: Int, mm: Int): RectF {
    val w = minOf(mm * 72f / 25.4f, box.width(), box.height() * bw / bh)
    val h = w * bh / bw
    val x = box.left + (box.width() - w) / 2
    return RectF(x, box.top, x + w, box.top + h)
}

/** The page handed to Android's print system: one PDF page with the sticker on it. */
fun stickerPdf(ctx: Context, bmp: Bitmap, attrs: PrintAttributes, mm: Int, out: java.io.OutputStream) {
    val pdf = PrintedPdfDocument(ctx, attrs)
    try {
        val page = pdf.startPage(0)
        page.canvas.drawBitmap(bmp, null, stickerPlace(RectF(page.info.contentRect), bmp.width, bmp.height, mm), Paint(Paint.FILTER_BITMAP_FLAG))
        pdf.finishPage(page)
        pdf.writeTo(out)
    } finally { pdf.close() }
}

private tailrec fun Context.activity(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.activity(); else -> null }

/** A logo as the site keeps it (r9Trim): transparent margins cut off, PNG, up to 600 points on the long side. */
private fun logoData(f: File): String? = try {
    val b0 = BitmapFactory.decodeFile(f.path)
    var l = b0.width; var t = b0.height; var r = -1; var bt = -1
    val row = IntArray(b0.width)
    for (y in 0 until b0.height) { b0.getPixels(row, 0, b0.width, 0, y, b0.width, 1)
        for (x in 0 until b0.width) if ((row[x] ushr 24) > 8) { if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > bt) bt = y } }
    val cut = if (r >= l && bt >= t && (r - l + 1 < b0.width || bt - t + 1 < b0.height)) Bitmap.createBitmap(b0, l, t, r - l + 1, bt - t + 1) else b0
    val k = minOf(1f, 600f / maxOf(cut.width, cut.height))
    val b = if (k < 1f) Bitmap.createScaledBitmap(cut, maxOf(1, (cut.width * k).toInt()), maxOf(1, (cut.height * k).toInt()), true) else cut
    val out = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 100, out)
    "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
} catch (e: Exception) { null }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerPage(st: AppState) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf<String?>(Repo.stickerSeed.also { Repo.stickerSeed = null }) }
    val logos = Repo.list("logos")
    var logoId by remember { mutableStateOf<String?>(null) }           // null: the first one; "none": no logo; "local": from this phone
    // a logo from the phone for this sticker only, kept nowhere
    var localLogo by remember { mutableStateOf<Bitmap?>(null) }
    var mid by remember { mutableStateOf(false) }
    var cap by remember { mutableStateOf("c1") }
    var custom by remember { mutableStateOf("") }
    var lang by remember(pick) { mutableStateOf<String?>(null) }      // a choice for one post does not stay on the next
    var mm by remember { mutableStateOf(50) }
    var name by remember { mutableStateOf("") }
    var rm by remember { mutableStateOf<JSONObject?>(null) }
    var dots by remember { mutableStateOf(384) }
    var big by remember { mutableStateOf(false) }   // the thermal drawing in the preview, the print window and the picture
    var devices by remember { mutableStateOf<List<android.bluetooth.BluetoothDevice>?>(null) }   // the list that is open
    var sending by remember { mutableStateOf(false) }
    var toPrint by remember { mutableStateOf<Bitmap?>(null) }
    fun listPrinters() {
        val a = BtPrint.adapter(ctx)
        when {
            a == null -> scope.launch { st.snack.showSnackbar(T["bt.no"]) }
            !a.isEnabled -> scope.launch { st.snack.showSnackbar(T["bt.off"]) }
            else -> devices = BtPrint.paired(ctx)
        }
    }
    val askBt = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) listPrinters() else scope.launch { st.snack.showSnackbar(T["bt.denied"]) } }
    val base = (Repo.D.optJSONObject("org")?.optString("qrBase")?.takeIf { it.isNotBlank() } ?: Net.base).trimEnd('/')
    val tmp = remember { File(File(ctx.cacheDir, "photos").apply { mkdirs() }, "logo.img") }
    val upload = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) scope.launch {
            val data = st.io {
                ctx.contentResolver.openInputStream(u)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                if (tmp.length() > 2 * 1024 * 1024) "big" else logoData(tmp)
            }.getOrNull()
            when (data) {
                null -> st.snack.showSnackbar(T["s.qrw.badImg"])
                "big" -> st.snack.showSnackbar(T["s.qrw.tooBig"])
                else -> if (!Repo.isAdmin()) {
                    localLogo = try { Base64.decode(data.substringAfter(","), Base64.DEFAULT).let { BitmapFactory.decodeByteArray(it, 0, it.size) } } catch (e: Exception) { null }
                    if (localLogo != null) logoId = "local" else st.snack.showSnackbar(T["s.qrw.badImg"])
                } else {
                    val id = Repo.newId("lg")
                    val label = name.trim().ifEmpty { Repo.orgName(T.lang) }.take(60)
                    val r = st.io { Repo.edit(listOf("logos")) { p -> val a = org.json.JSONArray().put(JSONObject().put("id", id).put("name", label).put("src", data).put("r9", 1))
                        p.optJSONArray("logos")?.let { old -> for (i in 0 until old.length()) a.put(old.get(i)) }; p.put("logos", a) } }.getOrNull()
                    if (r?.ok == true) { st.io { Repo.refresh() }; logoId = id; name = ""; st.changed(); st.snack.showSnackbar(T["s.qrw.added"]) }
                    else st.snack.showSnackbar(r?.let { deniedText(Repo.denied(it)) } ?: T["srv.off"])
                }
            }
        }
    }
    val p = pick?.let { Repo.post(it) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (p == null) {
            Text(T["s.qrw.lead"], style = MaterialTheme.typography.bodySmall, color = k.muted)
            SearchField(q, { q = it }, T["s.qrw.findP"])
            val list = Repo.posts().filter { it.optString("type") in KINDS && it.optString("vis") != "public" }
                .filter { x -> Find.postHit(x, q) }
            if (list.isEmpty()) Text(T["s.qrw.none"], style = MaterialTheme.typography.bodyMedium, color = k.muted)
            list.take(40).forEach { x ->
                Panel(onClick = { pick = x.optString("id") }, pad = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { TypeTile(x.optString("type"), 30.dp); Spacer(Modifier.width(10.dp))
                        Text(x.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
            }
        } else {
            val logo = if (logoId == "local") null else logos.firstOrNull { it.optString("id") == logoId } ?: if (logoId == "none") null else logos.firstOrNull()
            val useLocal = logoId == "local" && localLogo != null
            // the post's own language, else the person's: a post with no language came out in Hebrew
            val l = lang ?: p.optString("lang").takeIf { it == "en" || it == "he" } ?: if (T.lang == "he") "he" else "en"
            val caption = if (cap == "custom") custom.trim() else (if (l == "he") SiteText.HE else SiteText.EN)["s.qrw.$cap"] ?: ""
            val capErr = if (cap == "custom" && custom.isBlank()) T["s.qrw.capEmpty"] else ""
            val link = "$base/?page=post&id=${p.optString("id")}"
            val logoBmp by produceState<Bitmap?>(null, logo?.optString("src")) {
                value = logo?.optString("src")?.let { src -> withContext(Dispatchers.IO) { try { Repo.picture(src)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } } catch (e: Exception) { null } } }
            }
            val drawn = if (useLocal) localLogo else logoBmp
            val bmp = remember(link, caption, drawn, mid, p.optString("title"), big) { stickerBitmap(link, p.optString("title"), p.optString("lang") == "he", caption, drawn, mid, big) }
            // straight to a thermal printer: always the bigger, bold, black text
            val thermalBmp = remember(link, caption, drawn, mid, p.optString("title")) { stickerBitmap(link, p.optString("title"), p.optString("lang") == "he", caption, drawn, mid, true) }
            Panel(pad = PaddingValues(14.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (bmp != null) Image(bmp.asImageBitmap(), caption.ifEmpty { p.optString("title") }, Modifier.fillMaxWidth(.82f), contentScale = ContentScale.FillWidth)
                    else Text(T["s.qrw.pngFail"], color = k.warn)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KButton({
                    val a = ctx.activity(); val b = bmp
                    if (a != null && b != null) try {
                        (a.getSystemService(Context.PRINT_SERVICE) as PrintManager).print("Kohai " + p.optString("title").take(40), StickerPrint(a, b, "kohai-sticker", mm), null)
                    } catch (e: Exception) { scope.launch { st.snack.showSnackbar(T["err", "e" to (e.message ?: "print").take(80)]) } }
                }, Modifier.weight(1f), enabled = bmp != null && capErr.isEmpty()) { Icon(Icons.Outlined.Print, null); Spacer(Modifier.width(6.dp)); Text(T["s.qrw.print"]) }
                KOutlined({
                    val f = File(File(ctx.cacheDir, "photos").apply { mkdirs() }, "kohai-sticker.png")
                    f.outputStream().use { bmp?.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), T["post.share"]))
                }, Modifier.weight(1f), enabled = bmp != null && capErr.isEmpty()) { Icon(Icons.Outlined.Share, null); Spacer(Modifier.width(6.dp)); Text(T["post.share"], maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelTitle(T["bt.t"])
                    Text(T["bt.h"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                    Text(T["s.lb.dots"], style = MaterialTheme.typography.labelLarge, color = k.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KChip(T["s.lb.d384"], dots == 384) { dots = 384 }; KChip(T["s.lb.d576"], dots == 576) { dots = 576 } }
                    KOutlined({
                        toPrint = thermalBmp
                        if (android.os.Build.VERSION.SDK_INT >= 31 && androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.BLUETOOTH_CONNECT) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                            askBt.launch(android.Manifest.permission.BLUETOOTH_CONNECT) else listPrinters()
                    }, Modifier.fillMaxWidth(), enabled = bmp != null && capErr.isEmpty() && !sending) {
                        Icon(Icons.Outlined.Bluetooth, null); Spacer(Modifier.width(6.dp)); Text(T[if (sending) "s.lb.sending" else "bt.go"]) }
                }
            }
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelTitle(T["s.qrw.size"])
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30, 40, 50, 60, 80, 100).forEach { n -> KChip(T["s.qrw.mm", "n" to n], mm == n) { mm = n } } }
                    Text(T["s.qrw.sizeH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                    SwitchRow(T["bt.big"], big, T["bt.bigH"]) { big = it }
                }
            }
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelTitle(T["s.qrw.s2"])
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        logos.forEach { x ->
                            val on = x.optString("id") == logo?.optString("id")
                            Row(Modifier.clip(RoundedCornerShape(k.rs)).background(if (on) k.tonal else k.surface2).clickable { logoId = x.optString("id") }.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Pic(x.optString("src"), Modifier.width(56.dp).height(34.dp).background(Color.White), maxPx = 300)
                                Spacer(Modifier.width(8.dp))
                                Text(x.optString("name"), style = MaterialTheme.typography.labelLarge.copy(textDirection = Auto), color = if (on) k.onTonal else k.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(92.dp))
                                if (Repo.isAdmin()) IconButton({ rm = x }, Modifier.size(36.dp)) { Icon(Icons.Outlined.Close, T["s.qrw.rmLogo"], tint = k.muted, modifier = Modifier.size(18.dp)) }
                                else Spacer(Modifier.width(8.dp))
                            }
                        }
                        localLogo?.let { b ->
                            Row(Modifier.clip(RoundedCornerShape(k.rs)).background(if (useLocal) k.tonal else k.surface2).clickable { logoId = "local" }.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(b.asImageBitmap(), null, Modifier.width(56.dp).height(34.dp).background(Color.White), contentScale = ContentScale.Fit)
                                Spacer(Modifier.width(8.dp))
                                Text(T["qr.local"], style = MaterialTheme.typography.labelLarge, color = if (useLocal) k.onTonal else k.text, maxLines = 1)
                                IconButton({ localLogo = null; if (logoId == "local") logoId = "none" }, Modifier.size(36.dp)) { Icon(Icons.Outlined.Close, T["qr.localRm"], tint = k.muted, modifier = Modifier.size(18.dp)) }
                            }
                        }
                        KChip(T["s.qrw.noLogo"], logo == null && !useLocal, icon = Icons.Outlined.HideImage) { logoId = "none" }
                    }
                    if (logo != null || useLocal) SwitchRow(T["s.qrw.mid"], mid) { mid = it }
                    if (!Repo.isAdmin()) {
                        KOutlined({ upload.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Icon(Icons.Outlined.Upload, null); Spacer(Modifier.width(6.dp)); Text(T["qr.localPick"]) }
                        Text(T["qr.localH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                    } else {
                        OutlinedTextField(name, { name = it.take(60) }, colors = fieldColors(), label = { Text(T["s.qrw.logoName"]) }, placeholder = { Text(Repo.orgName(T.lang)) }, singleLine = true,
                            modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                        KOutlined({ upload.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Icon(Icons.Outlined.Upload, null); Spacer(Modifier.width(6.dp)); Text(T["s.qrw.upload"]) }
                    }
                }
            }
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelTitle(T["s.qrw.s3"])
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { KChip("עברית", l == "he") { lang = "he" }; KChip("English", l == "en") { lang = "en" } }
                    listOf("c1", "c2", "c3").forEach { c -> KChip((if (l == "he") SiteText.HE else SiteText.EN)["s.qrw.$c"] ?: c, cap == c) { cap = c } }
                    KChip(T["s.qrw.custom"], cap == "custom") { cap = "custom" }
                    // the text goes on the sticker as it is typed; a check button and the keyboard's Done close the typing,
                    // and the line under the field says where it went
                    val focus = androidx.compose.ui.platform.LocalFocusManager.current
                    if (cap == "custom") OutlinedTextField(custom, { custom = it.take(56) }, colors = fieldColors(), label = { Text(T["s.qrw.customP"]) }, singleLine = true, isError = capErr.isNotEmpty(),
                        supportingText = { Text(if (capErr.isNotEmpty()) capErr else T["qr.customOn", "n" to custom.length]) },
                        trailingIcon = { androidx.compose.material3.IconButton({ focus.clearFocus() }) {
                            Icon(androidx.compose.material.icons.Icons.Outlined.Check, T["qr.customDone"], tint = k.primary) } },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { focus.clearFocus() }),
                        modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                }
            }
            KOutlined({ pick = null }, Modifier.fillMaxWidth()) { Text(T["qr.other"]) }
        }
        Spacer(Modifier.height(8.dp))
    }
    devices?.let { list ->
        AlertDialog(onDismissRequest = { devices = null }, containerColor = k.solid,
            title = { Text(T["bt.pick"], color = k.text) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                if (list.isEmpty()) Text(T["bt.none"], style = MaterialTheme.typography.bodyMedium, color = k.text)
                list.forEach { d ->
                    @Suppress("MissingPermission") val label = try { d.name } catch (e: SecurityException) { null } ?: d.address
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).clickable {
                        devices = null; val b = toPrint ?: return@clickable
                        sending = true
                        scope.launch {
                            val r = st.io { BtPrint.send(ctx, d, BtPrint.data(b, dots)) }
                            sending = false
                            val e = r.getOrNull() ?: (r.exceptionOrNull()?.message ?: "bluetooth")
                            st.snack.showSnackbar(when (e) { "" -> T["s.lb.sent"]; "noChar" -> T["s.lb.noChar"]; "connect" -> T["bt.connect"]; else -> T["s.lb.fail", "x" to e.take(80)] })
                        }
                    }.padding(vertical = 12.dp, horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Print, null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(12.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } },
            confirmButton = { TextButton({ devices = null; try { ctx.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) } catch (_: Exception) {} }) { Text(T["bt.settings"]) } },
            dismissButton = { TextButton({ devices = null }) { Text(T["s.db.cancel"]) } })
    }
    rm?.let { x ->
        AlertDialog(onDismissRequest = { rm = null }, containerColor = k.solid,
            title = { Text(T["s.qrw.rmLogo"], color = k.text) },
            text = { Text(T["s.qrw.rmQ", "n" to x.optString("name")], style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text) },
            confirmButton = { TextButton({
                rm = null
                scope.launch {
                    val r = st.io { Repo.edit(listOf("logos")) { p -> val a = org.json.JSONArray()
                        p.optJSONArray("logos")?.let { old -> for (i in 0 until old.length()) old.optJSONObject(i)?.takeIf { it.optString("id") != x.optString("id") }?.let { a.put(it) } }; p.put("logos", a) } }.getOrNull()
                    if (r?.ok == true) { if (logoId == x.optString("id")) logoId = null; st.changed() } else st.snack.showSnackbar(r?.let { deniedText(Repo.denied(it)) } ?: T["srv.off"])
                }
            }) { Text(T["x.remove"], color = k.warn) } },
            dismissButton = { TextButton({ rm = null }) { Text(T["s.db.cancel"]) } })
    }
}
