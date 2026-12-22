package org.vestacorelabs.kohai

import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.PlayCircle
import kotlinx.coroutines.withContext

/** Text in its own direction: Hebrew right to left, English left to right, whatever the app's language. */
val Auto = TextDirection.Content
/** The side the screen starts from. A line that fills its row keeps to it, so an English title on a Hebrew screen stays
 *  next to its number or icon (its words still run in their own direction). */
val Side: androidx.compose.ui.text.style.TextAlign get() = if (T.rtl) androidx.compose.ui.text.style.TextAlign.Right else androidx.compose.ui.text.style.TextAlign.Left

fun typeIcon(t: String): ImageVector = when (t) {
    "guide" -> Icons.AutoMirrored.Rounded.MenuBook
    "question" -> Icons.AutoMirrored.Rounded.HelpOutline
    "issue" -> Icons.Rounded.Build
    "file" -> Icons.Rounded.Description
    "photo" -> Icons.Rounded.Image
    else -> Icons.AutoMirrored.Rounded.Article
}

val CatIcon = Icons.Rounded.Category

/** A panel of the site: the surface of the look, a thin line, the look's corner. Fluent adds a colored start edge. */
@Composable
fun Panel(modifier: Modifier = Modifier, edge: Color? = null, tone: Color? = null, onClick: (() -> Unit)? = null,
          pad: PaddingValues = PaddingValues(14.dp), content: @Composable ColumnScope.() -> Unit) {
    val k = LocalLook.current
    val shape = RoundedCornerShape(k.r)
    // a card that grows or shrinks (a section opened, a line added) does it softly
    val m = modifier.fillMaxWidth().clip(shape).background(tone ?: k.surface).border(BorderStroke(1.dp, k.line), shape)
        .animateContentSize(androidx.compose.animation.core.tween(180))
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    if (k.edge && edge != null) Row(m.height(IntrinsicSize.Min)) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(edge))
        Column(Modifier.weight(1f).padding(pad), content = content)
    } else Column(m.padding(pad), content = content)
}

/** A chip like the site's: filled with the primary when on (Nothing: with the text color; Liquid light: white). */
@Composable
fun KChip(label: String, on: Boolean, icon: ImageVector? = null, count: Int? = null, onClick: () -> Unit) {
    val k = LocalLook.current
    val bg = when { !on -> k.surface; k.inkOn -> k.text; k.floating && !k.dark -> Color.White; k.floating -> Color(0xE6FFFFFF); else -> k.primary }
    val fg = when { !on -> k.text; k.inkOn -> k.bg; k.floating && !k.dark -> k.primary; k.floating -> Navy; else -> k.onPrimary }
    val shape = RoundedCornerShape(k.rs)
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    Row(Modifier.clip(shape).background(bg).border(1.dp, if (on) bg else k.line, shape).clickable { fm.clearFocus(); onClick() }
        .padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(17.dp))
        Text(label, color = fg, style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium),
            maxLines = 1, softWrap = false)
        if (count != null) Text(count.toString(), color = fg.copy(alpha = .75f), style = MaterialTheme.typography.labelMedium)
    }
}

/** The search box of the site: a white field with the line and the look's corner. */
@Composable
fun SearchField(value: String, onChange: (String) -> Unit, hint: String,
                focus: androidx.compose.ui.focus.FocusRequester? = null, onGo: (() -> Unit)? = null) {
    val k = LocalLook.current
    val shape = RoundedCornerShape(k.rSearch)
    Row(Modifier.fillMaxWidth().height(48.dp).clip(shape).background(if (k.dark) k.solid else Color.White).border(1.dp, k.line, shape)
        .padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Search, null, tint = k.muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(hint, color = k.muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(value, onChange, singleLine = true,
                modifier = Modifier.fillMaxWidth().let { m -> if (focus != null) m.focusRequester(focus) else m },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = k.text, textDirection = Auto), cursorBrush = SolidColor(k.primary),
                keyboardOptions = if (onGo != null) androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search) else androidx.compose.foundation.text.KeyboardOptions.Default,
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onGo?.invoke() }))
        }
        // an X at the other end clears the field, as on the site
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { onChange("") },
                contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, T["s.gs.clear"], tint = k.muted, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** A section title inside a panel, with the line under it, as on the site. */
@Composable
fun PanelTitle(text: String, icon: ImageVector? = null, end: @Composable (() -> Unit)? = null) {
    val k = LocalLook.current
    // the global search opened this page at this card (Find.kt): brought into view and marked for a moment, as the
    // site marks the section it jumps to
    val hit = Find.target == text
    val at = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    androidx.compose.runtime.LaunchedEffect(hit) {
        if (hit) { kotlinx.coroutines.delay(250); at.bringIntoView(); kotlinx.coroutines.delay(2400); if (Find.target == text) Find.target = null }
    }
    Row(Modifier.fillMaxWidth().bringIntoViewRequester(at)
        .then(if (hit) Modifier.border(2.dp, k.primary, RoundedCornerShape(8.dp)).padding(6.dp) else Modifier)
        .padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.titleMedium, color = k.text, modifier = Modifier.weight(1f))
        end?.invoke()
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
    Spacer(Modifier.height(8.dp))
}

/** The type of a post: its icon in its color, and the name next to it, small, as on the site's cards. */
@Composable
fun TypeMark(type: String) {
    val k = LocalLook.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(typeIcon(type), null, tint = k.typeColor(type), modifier = Modifier.size(16.dp))
        Text(T["type.$type"], style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = k.text)
    }
}

/** The type of a post as a small tile with its icon (onboarding and notifications). */
@Composable
fun TypeTile(type: String, size: Dp = 36.dp) {
    val k = LocalLook.current
    Box(Modifier.size(size).clip(RoundedCornerShape(k.rs.coerceAtMost(12.dp))).background(k.typeColor(type).copy(alpha = .14f)),
        contentAlignment = Alignment.Center) {
        Icon(typeIcon(type), null, tint = k.typeColor(type), modifier = Modifier.size(size * 0.55f))
    }
}

/** The Kohai mark, Kohai, and the organization's name under it: the site's header. */
@Composable
fun HeaderBrand(org: String) {
    val k = LocalLook.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        // the organization's logo in place of the mark, at its height and its own width, as on the site
        val logo = orgLogoBitmap().takeIf { !Repo.isPublic }
        if (logo != null) Image(logo, org.ifEmpty { "logo" }, Modifier.height(34.dp).widthIn(max = 100.dp).clip(RoundedCornerShape(8.dp)).background(Color.White).padding(3.dp), contentScale = ContentScale.Fit)
        else Image(painterResource(R.drawable.kohai_mark), null, Modifier.size(34.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text("Kohai", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, textDirection = TextDirection.Ltr), color = k.text)
            if (org.isNotEmpty()) Text(org, style = MaterialTheme.typography.labelMedium.copy(textDirection = Auto), color = k.muted,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
        }
    }
}

/** The stacked lockup (mark, Kohai, "Fixed it? Forward it."), centered: sign-in and connecting. */
@Composable
fun StackedLogo(height: androidx.compose.ui.unit.Dp = 150.dp) {
    val k = LocalLook.current
    Image(painterResource(if (k.dark) R.drawable.brand_stacked_dark else R.drawable.brand_stacked_light), "Kohai",
        Modifier.fillMaxWidth().height(height), contentScale = ContentScale.Fit)
}

/** "מבית" / "By" over the Vesta Core Labs logo, centered, with a line above: the menu and the sign-in page. */
@Composable
fun FromVcl(modifier: Modifier = Modifier) {
    val k = LocalLook.current
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        Spacer(Modifier.height(10.dp))
        Text(T["by"], style = MaterialTheme.typography.labelSmall, color = k.muted)
        Spacer(Modifier.height(4.dp))
        Image(painterResource(if (k.dark) R.drawable.brand_vcl_dark else R.drawable.brand_vcl_light), "Vesta Core Labs",
            Modifier.width(132.dp).height(42.dp), contentScale = ContentScale.Fit)
    }
}

/* Pictures already decoded in this run of the app. Without it every picture started from a gray box each time its
   card came back on screen (scrolling, going back, a list that redraws): the file was read, decrypted and decoded
   again, and the card changed height when it arrived.
   Kept only where pictures may be kept at all (a working Keystore), and dropped at sign-out with the files. */
private val picMem = object : android.util.LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8).coerceAtMost(48L * 1024 * 1024).toInt()) {
    override fun sizeOf(key: String, v: ImageBitmap) = v.width * v.height * 4
}
private val picShape = java.util.concurrent.ConcurrentHashMap<String, Float>()  // width / height: the place is kept while a picture loads again
private fun picKey(url: String, maxPx: Int) = "$maxPx|" + if (url.startsWith("data:")) "d${url.length}:${url.hashCode()}" else url
fun forgetPics() { picMem.evictAll(); picShape.clear() }

/** A picture from the server (or a data: address), kept on the phone once it was shown. Big pictures are scaled down. */
@Composable
fun Pic(url: String, modifier: Modifier = Modifier, maxPx: Int = 1400, fill: Boolean = false, crop: Boolean = false) {
    val k = LocalLook.current
    val key = picKey(url, maxPx)
    val img by produceState<ImageBitmap?>(picMem.get(key), url) {
        if (value != null) return@produceState
        // a picture just added may still be processed on the server (it answers 409 until it is ready): asked again a
        // few times, so it shows without leaving the post
        for (attempt in 0 until 8) {
        if (attempt > 0) kotlinx.coroutines.delay(600L * attempt)
        value = withContext(Dispatchers.IO) {
            try {
                val b = Repo.picture(url) ?: return@withContext null
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(b, 0, b.size, o)
                var s = 1
                while (o.outWidth / (s * 2) >= maxPx) s *= 2
                BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap()
            } catch (e: Exception) { null }
        }?.also { if (Vault.ok && it.height > 0) { picMem.put(key, it); picShape[key] = it.width.toFloat() / it.height } }
        // asked again only while the server is still processing it (409): a picture that is gone (404), not allowed, or
        // without signal was asked 8 more times, each with its own retries, and filled the queue for the others
        if (value != null || !url.startsWith("/api/media/") || !Repo.pictureProcessing(url)) break
        }
    }
    val m = modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs))
    val i = img
    if (crop) { if (i != null) Image(i, null, modifier, contentScale = ContentScale.Crop) else Box(modifier.background(k.surface2)); return }   // a person's picture in its circle
    if (i != null && fill) Image(i, null, m, contentScale = ContentScale.FillBounds)   // the caller gave the picture's own shape
    else if (i != null) Image(i, null, m.heightIn(max = 420.dp), contentScale = ContentScale.Fit)
    else Box((picShape[key]?.let { m.heightIn(max = 420.dp).aspectRatio(it, matchHeightConstraintsFirst = false) } ?: m.heightIn(min = 120.dp, max = 120.dp)).background(k.surface2))
}

/** The first letters of a name in a circle, the same color for the same name. Nothing: an outlined circle. */
@Composable
fun Avatar(name: String, size: Dp = 40.dp) {
    val k = LocalLook.current
    // one letter, like the site's picture (it showed two here and one there), and never a key of the public network
    val shown = Repo.seen(name).trim()
    val ini = if (shown.isEmpty()) "?" else String(Character.toChars(shown.codePointAt(0))).uppercase()
    val tones = listOf(Color(0xFF0053C5), Color(0xFF0B4CB0), Color(0xFF1B6E8F), Color(0xFF3B4FA8), Color(0xFF0E2A47))
    val bg = tones[(name.hashCode() and 0x7fffffff) % tones.size]
    val style = if (size >= 56.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelLarge
    // the person's own picture when they have one, as on the site (the app showed the letter for everyone)
    Repo.photoOf(name)?.let { ph -> Pic(ph, Modifier.size(size).clip(CircleShape), maxPx = 256, crop = true); return }
    if (k.outlined) Box(Modifier.size(size).clip(CircleShape).border(1.dp, k.text, CircleShape), contentAlignment = Alignment.Center) {
        Text(ini, color = k.text, style = style)
    } else Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(ini, color = Color.White, style = style)
    }
}

/** Buttons with the site's corners (Material 10, Fluent 6, Nothing round, Liquid 16), not Compose's full pill. */
/** A text field still empty: the save button stays pressable and says so, instead of a grey button that does
 *  nothing. */
@Composable
fun blankGuard(blank: Boolean, onClick: () -> Unit): () -> Unit {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    return { fm.clearFocus(); if (blank) android.widget.Toast.makeText(ctx, T["need.fill"], android.widget.Toast.LENGTH_SHORT).show() else onClick() }
}

@Composable
fun KButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, blank: Boolean = false,
            content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val k = LocalLook.current
    androidx.compose.material3.Button(blankGuard(blank, onClick), modifier.heightIn(min = 46.dp), enabled, shape = RoundedCornerShape(k.rs),
        colors = if (k.inkOn) androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = k.text, contentColor = k.bg)
        else androidx.compose.material3.ButtonDefaults.buttonColors(), content = content)
}

@Composable
fun KOutlined(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, blank: Boolean = false,
              content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val k = LocalLook.current
    androidx.compose.material3.OutlinedButton(blankGuard(blank, onClick), modifier.heightIn(min = 44.dp), enabled, shape = RoundedCornerShape(k.rs),
        border = BorderStroke(1.dp, if (enabled) k.line.copy(alpha = 1f).let { if (k.dark) k.muted.copy(alpha = .5f) else k.primary.copy(alpha = .35f) } else k.line),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = k.surface, contentColor = if (k.inkOn) k.text else k.primary),
        content = content)
}

private fun fieldBg(k: Look) = when { !k.dark -> Color.White; k.floating -> Color(0x38000000); else -> k.solid }

/** Fields: white (or the dark surface) with the look's line, the primary when focused, like the site's fields. */
@Composable
fun fieldColors() = LocalLook.current.let { k ->
    androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        // Liquid dark: a shaded glass field. A solid one left a lighter patch behind the floating label, because the
        // panel under it is lit by the background while the field was near black.
        focusedContainerColor = fieldBg(k), unfocusedContainerColor = fieldBg(k),
        unfocusedBorderColor = if (k.dark) k.muted.copy(alpha = .35f) else k.primary.copy(alpha = .22f), focusedBorderColor = k.primary,
        focusedLabelColor = k.primary, unfocusedLabelColor = k.muted, cursorColor = k.primary)
}

/** The category's symbol (the site keeps a Material Symbols name). The common ones; others get the general mark. */
fun catIcon(name: String?): ImageVector = when (name) {
    "print", "print_disabled" -> Icons.Rounded.Print
    "lan", "settings_ethernet", "hub" -> Icons.Rounded.Lan
    "router" -> Icons.Rounded.Router
    "wifi", "network_wifi", "wifi_tethering" -> Icons.Rounded.Wifi
    "computer", "desktop_windows", "laptop_windows", "monitor" -> Icons.Rounded.Computer
    "laptop" -> Icons.Rounded.Laptop
    "smartphone", "phone_android", "phone_iphone" -> Icons.Rounded.PhoneAndroid
    "call", "phone", "phone_in_talk" -> Icons.Rounded.Call
    "terminal" -> Icons.Rounded.Terminal
    "android" -> Icons.Rounded.Android
    "window" -> Icons.Rounded.Window
    "mail" -> Icons.Rounded.Mail
    "key", "vpn_key", "lock" -> Icons.Rounded.Key
    "description", "article", "policy", "rule", "fact_check", "gavel" -> Icons.Rounded.Description
    "construction", "handyman", "build", "hardware", "home_repair_service" -> Icons.Rounded.Handyman
    "shield", "security", "health_and_safety", "verified_user" -> Icons.Rounded.Shield
    "videocam", "photo_camera", "camera" -> Icons.Rounded.Videocam
    "cable" -> Icons.Rounded.Cable
    "power", "electrical_services", "bolt" -> Icons.Rounded.Bolt
    "credit_card", "badge", "contactless" -> Icons.Rounded.CreditCard
    "storage", "dns" -> Icons.Rounded.Storage
    "cloud" -> Icons.Rounded.Cloud
    "school", "menu_book" -> Icons.Rounded.School
    else -> Icons.Rounded.Category
}

/**
 * The top and bottom bars blend into the look's background instead of a solid band:
 * a light tint of the page color, a thin glow along the edge that faces the content, and a small soft
 * shadow just past it.
 */
fun Modifier.barBlend(k: Look, top: Boolean): Modifier = this
    .background(androidx.compose.ui.graphics.Brush.verticalGradient(
        (if (k.dark) listOf(.12f, .42f) else listOf(.15f, .5f)).let { (far, near) ->
            if (top) listOf(k.bg.copy(alpha = far), k.bg.copy(alpha = near)) else listOf(k.bg.copy(alpha = near), k.bg.copy(alpha = far)) }))
    .drawWithContent {
        drawContent()
        val edgeY = if (top) size.height else 0f
        val sh = 10.dp.toPx()
        val shade = if (k.dark) Color.Black.copy(alpha = .28f) else Navy.copy(alpha = .07f)
        drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                if (top) listOf(shade, Color.Transparent) else listOf(Color.Transparent, shade),
                startY = if (top) edgeY else edgeY - sh, endY = if (top) edgeY + sh else edgeY),
            topLeft = androidx.compose.ui.geometry.Offset(0f, if (top) edgeY else edgeY - sh),
            size = androidx.compose.ui.geometry.Size(size.width, sh))
        val glow = (if (k.inkOn && !k.dark) k.text else k.primary).copy(alpha = if (k.dark) .45f else .28f)
        drawRect(
            androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, glow, glow.copy(alpha = glow.alpha * .6f), Color.Transparent)),
            topLeft = androidx.compose.ui.geometry.Offset(0f, if (top) edgeY - 1.dp.toPx() else 0f),
            size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
    }

/**
 * A video of a post, inside the app (it opened the site before). A file from this server is fetched over the app's own
 * pinned connection into the cache and played from there; a YouTube video opens in YouTube.
 */
@Composable
fun VideoButton(v: org.json.JSONObject, n: Int) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val k = LocalLook.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var file by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<java.io.File?>(null) }
    var busy by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var failed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // a YouTube video added before its name was kept: the name is asked once, instead of "Video 1"
    var ytName by androidx.compose.runtime.remember(v.optString("id")) { androidx.compose.runtime.mutableStateOf("") }
    if (v.optString("k") == "y" && v.optString("n").isEmpty())
        androidx.compose.runtime.LaunchedEffect(v.optString("id")) { ytName = ytTitle(v.optString("id")) }
    val label = v.optString("n").ifEmpty { ytName }.ifEmpty { T["post.videoN", "n" to n] }
    KOutlined({
        if (v.optString("k") == "y") {
            ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.youtube.com/watch?v=" + v.optString("id"))))
            return@KOutlined
        }
        val u = v.optString("u")
        val f = java.io.File(ctx.cacheDir, "video-" + u.substringAfterLast('/') + ".mp4")
        if (f.exists() && f.length() > 0) { file = f; return@KOutlined }
        busy = true; failed = false
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try { Net.bytes(u).takeIf { it.ok }?.bytes?.let { f.writeBytes(it); true } ?: false } catch (e: Exception) { false }
            }
            busy = false
            if (ok) file = f else failed = true
        }
    }, Modifier.fillMaxWidth(), enabled = !busy) {
        Icon(Icons.Outlined.PlayCircle, null); Spacer(Modifier.width(6.dp))
        Text(if (busy) T["loading"] else if (failed) T["post.videoFail"] else label, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
    file?.let { f ->
        androidx.compose.ui.window.Dialog(onDismissRequest = { file = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxWidth().background(Color.Black).padding(vertical = 8.dp)) {
                androidx.compose.ui.viewinterop.AndroidView(factory = { c ->
                    android.widget.VideoView(c).apply {
                        val mc = android.widget.MediaController(c); mc.setAnchorView(this); setMediaController(mc)
                        setVideoPath(f.absolutePath); setOnPreparedListener { start() }
                    }
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp))
            }
        }
    }
}

/**
 * A job field that opens the list of jobs under it (the system's list and the organization's own), filtered by what is
 * typed; picking one fills the field (free: what was typed is kept as it is, like the site's
 * job title with its suggestions. Not free: only a job from the list counts, and pick gets its id ("" for none).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun JobField(value: String, label: String, modifier: Modifier = Modifier, free: Boolean = true, none: String = "", pick: (text: String, id: String) -> Unit) {
    val k = LocalLook.current
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var text by androidx.compose.runtime.remember(value) { androidx.compose.runtime.mutableStateOf(value) }
    val q = text.trim()
    val all = androidx.compose.runtime.remember(T.lang) { Jobs.list().map { it.optString("id") to it.optString(T.lang).ifEmpty { it.optString("en") } } }
    // everything while the field shows the chosen job or nothing; what matches once something else is typed
    val shown = (if (q.isEmpty() || q == value.trim()) all else all.filter { it.second.contains(q, true) }).take(60)
    // after a choice the field lets go: no cursor and no keyboard left behind
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    androidx.compose.material3.ExposedDropdownMenuBox(open, { open = it }, modifier) {
        androidx.compose.material3.OutlinedTextField(text, { v -> text = v.take(80); open = true; if (free) pick(text, "") else if (v.isBlank()) pick("", "") },
            colors = fieldColors(), label = { Text(label) }, singleLine = true,
            trailingIcon = { androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryEditable),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
        ExposedDropdownMenu(open && (shown.isNotEmpty() || none.isNotEmpty()), { open = false; if (!free) text = value; focus.clearFocus() }, containerColor = k.solid) {
            if (none.isNotEmpty()) androidx.compose.material3.DropdownMenuItem({ Text(none, color = k.muted) }, { text = ""; open = false; pick("", ""); focus.clearFocus() })
            shown.forEach { (id, name) ->
                androidx.compose.material3.DropdownMenuItem({ Text(name, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text) },
                    { text = name; open = false; pick(name, id); focus.clearFocus() }) }
        }
    }
}



/** The organization's logo cut to its own edges (an older upload was a square with empty edges). The server keeps it
 *  as a file (/api/media/...), so it is fetched once in the background and kept with the other pictures; an upload
 *  not yet sent is a data link. Found on the test phone: only data links were read, so the logo never showed. */
private val logoCache = mutableMapOf<String, androidx.compose.ui.graphics.ImageBitmap?>()
@Composable
fun orgLogoBitmap(): androidx.compose.ui.graphics.ImageBitmap? {
    val s = Repo.D.optJSONObject("org")?.optString("logo").orEmpty()
    val got by produceState(logoCache[s], s) {
        if (s.isEmpty()) { value = null; return@produceState }
        if (logoCache.containsKey(s)) { value = logoCache[s]; return@produceState }
        val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try { Repo.picture(s)?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }?.let { trimLogo(it) }?.asImageBitmap() } catch (e: Exception) { null }
        }
        if (bmp != null) logoCache[s] = bmp
        value = bmp
    }
    return if (s.isEmpty()) null else got
}

fun trimLogo(b: android.graphics.Bitmap): android.graphics.Bitmap {
    var l = b.width; var r = -1; var t = b.height; var bo = -1
    val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
    for (y in 0 until b.height) for (x in 0 until b.width) if ((px[y * b.width + x] ushr 24) > 8) { if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > bo) bo = y }
    return if (r < 0) b else android.graphics.Bitmap.createBitmap(b, l, t, r - l + 1, bo - t + 1)
}


/* The floating messages ("saved" and the like) close by themselves after 2 to 4 seconds. They stayed much longer
   (Android stretches a short message when an accessibility service is on, and several in a row
   waited for each other. */
@Composable
fun KSnackHost(state: androidx.compose.material3.SnackbarHostState) {
    val data = state.currentSnackbarData
    LaunchedEffect(data) {
        // "no connection" is the job of the no-connection screen, not a floating message
        if (data != null && data.visuals.message.contains(T["srv.off"])) {
            data.dismiss(); Net.online.value = false
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Net.ping() }
            return@LaunchedEffect
        }
        if (data != null) { kotlinx.coroutines.delay((1800L + data.visuals.message.length * 40L).coerceIn(2000L, 4000L)); data.dismiss() }
    }
    androidx.compose.material3.SnackbarHost(state)
}

/** Tells the phone's password manager (Google Password Manager or another) what a field holds, so it offers saved
 *  accounts and strong new passwords as in other apps. */
fun Modifier.fillAs(vararg t: androidx.compose.ui.autofill.ContentType): Modifier =
    this.then(Modifier.semantics { contentType = t.reduce { a, b -> a + b } })

/** The line every settings page and the privacy notice of a public network carry. */
@Composable
fun PublicWarn(admin: Boolean = false, modifier: Modifier = Modifier) {
    val k = LocalLook.current
    val shape = RoundedCornerShape(12.dp)
    Row(modifier.fillMaxWidth().clip(shape).background(k.warn.copy(alpha = .12f)).border(1.dp, k.warn.copy(alpha = .35f), shape).padding(12.dp),
        verticalAlignment = Alignment.Top) {
        Icon(Icons.Outlined.Public, null, tint = k.warn, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(T["s.pub.warnT"], style = MaterialTheme.typography.titleSmall, color = k.text)
            Text(T[if (admin) "s.pub.warnA" else "s.pub.warnU"], style = MaterialTheme.typography.bodySmall, color = k.text)
        }
    }
}


/**
 * A text field lets go (and the keyboard closes) when the page is dragged by a finger. Only a finger on the screen: the
 * page also scrolls by itself to show a field the keyboard would cover, and that scroll comes with the same source as a
 * drag, so the keyboard closed a moment after it opened.
 * 
 */
@Composable
fun Modifier.letGoOnDrag(fm: androidx.compose.ui.focus.FocusManager): Modifier {
    val finger = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val conn = remember(fm) { object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
        override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
            @Suppress("DEPRECATION")
            if (finger.get() && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.Drag && kotlin.math.abs(available.y) > 2f) fm.clearFocus()
            return androidx.compose.ui.geometry.Offset.Zero
        } } }
    return this.pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); finger.set(e.changes.any { it.pressed }) } } }
        .nestedScroll(conn)
}
