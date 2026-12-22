package org.vestacorelabs.kohai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

/*
 * The cover of the profile, as on the site (template.html: BANNERS, bannerModal, setBanner, pickImage('banner')):
 * one of three built-in covers (lines, grid, sky) kept in the account as bannerPreset, or a picture of the person's
 * own kept as banner. Choosing a built-in cover removes the picture, as the site does.
 */

val COVERS = listOf("lines", "grid", "sky")

/** The built-in covers, drawn with the site's colors. */
fun Modifier.coverPaint(kind: String): Modifier = when (kind) {
    "grid" -> background(Brush.linearGradient(listOf(Color(0xFF0E2A47), Color(0xFF0A1A33)))).drawBehind {
        val step = 28.dp.toPx(); val c = Color(0x1FA8D4F0)
        var x = 0f; while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
        var y = 0f; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), 1f); y += step }
    }
    "sky" -> background(Brush.verticalGradient(listOf(Color(0xFFF1FAFF), Color(0xFFA8D4F0), Color(0xFF5FA3E6)))).drawBehind {
        drawLine(Color(0x80FFFFFF), Offset(0f, size.height * .66f), Offset(size.width, size.height * .52f), 2.dp.toPx())
    }
    else -> background(Brush.linearGradient(listOf(Color(0xFF0B4CB0), Color(0xFF0053C5), Color(0xFF0A3F96)))).drawBehind {
        val step = 34.dp.toPx(); val c = Color(0x0FFFFFFF); val lean = size.height * .47f
        var x = -lean; while (x < size.width + lean) { drawLine(c, Offset(x + lean, 0f), Offset(x, size.height), 1f); x += step }
        drawLine(Color(0x73A8D4F0), Offset(size.width * .7f + lean, 0f), Offset(size.width * .7f, size.height), 1.5.dp.toPx())
    }
}

/** A cover picture cut to the site's shape (1500 x 400, from the middle) as JPEG. */
fun coverJpeg(f: File): String? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, o)
    var s = 1; while (maxOf(o.outWidth, o.outHeight) / (s * 2) >= 1600) s *= 2
    val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    val w = 1500; val h = 400
    val k = maxOf(w.toFloat() / b.width, h.toFloat() / b.height)
    val sw = (w / k).toInt().coerceIn(1, b.width); val sh = (h / k).toInt().coerceIn(1, b.height)
    val cut = Bitmap.createBitmap(b, (b.width - sw) / 2, (b.height - sh) / 2, sw, sh)
    val out = ByteArrayOutputStream(); Bitmap.createScaledBitmap(cut, w, h, true).compress(Bitmap.CompressFormat.JPEG, 82, out)
    "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
} catch (e: Exception) { null }

/** The cover at the top of my profile with the "Cover" button, and the window that chooses one. */
@Composable
fun ProfileCover(st: AppState, u: JSONObject, modifier: Modifier = Modifier) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    val pic = u.optString("banner")
    val cur = if (pic.isNotEmpty()) "photo" else u.optString("bannerPreset").ifEmpty { "lines" }
    fun told(r: Res?, done: String) = scope.launch {
        st.changed(); st.snack.showSnackbar(if (r?.ok == true) done else T["err", "e" to (r?.err() ?: T["srv.off"])])
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val data = st.io {
                val f = File(File(ctx.cacheDir, "photos").apply { mkdirs() }, "cover-" + System.currentTimeMillis() + ".img")
                ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                coverJpeg(f).also { f.delete() }
            }.getOrNull()
            if (data == null) st.snack.showSnackbar(T["s.img.bad"])
            else told(st.io { Repo.setMine("banner", data) }.getOrNull(), T["s.img.bannerSaved"])
        }
    }
    Box(modifier.fillMaxWidth().height(84.dp)) {
        if (pic.isNotEmpty()) Pic(pic, Modifier.fillMaxSize(), maxPx = 1500, crop = true) else Box(Modifier.fillMaxSize().coverPaint(cur))
        Row(Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(k.rs)).background(Color(0x8C0A1A33)).clickable { open = true }
            .padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Wallpaper, null, tint = Color.White, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
            Text(T["s.bn.change"], style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
        }
    }
    if (open) AlertDialog(onDismissRequest = { open = false }, containerColor = k.solid,
        title = { Text(T["s.bn.title"], color = k.text) },
        text = {
            @Composable fun Opt(on: Boolean, label: String, tap: () -> Unit, prev: @Composable () -> Unit) =
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).border(if (on) 2.dp else 1.dp, if (on) k.primary else k.line, RoundedCornerShape(k.rs))
                    .clickable(onClick = tap).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(96.dp).height(34.dp).clip(RoundedCornerShape(6.dp))) { prev() }
                    Spacer(Modifier.width(12.dp))
                    Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal), color = k.text)
                }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                COVERS.forEach { c ->
                    Opt(cur == c, T["s.bn.$c"], {
                        open = false
                        // the site's setBanner: the picture goes, the built-in cover is kept
                        scope.launch {
                            val r = st.io { if (pic.isNotEmpty()) Repo.setMine("banner", ""); Repo.setMine("bannerPreset", c) }.getOrNull()
                            st.changed(); if (r?.ok != true) st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
                        }
                    }) { Box(Modifier.fillMaxSize().coverPaint(c)) }
                }
                Opt(cur == "photo", T[if (pic.isNotEmpty()) "s.bn.photoNow" else "s.bn.photo"], { open = false; pick.launch("image/*") }) {
                    if (pic.isNotEmpty()) Pic(pic, Modifier.fillMaxSize(), maxPx = 400, crop = true)
                    else Box(Modifier.fillMaxSize().background(k.surface2), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.AddPhotoAlternate, null, tint = k.muted) }
                }
            }
        },
        confirmButton = { TextButton({ open = false }) { Text(T["cancel"]) } })
}
