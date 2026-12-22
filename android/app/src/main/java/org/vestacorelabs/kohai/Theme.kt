package org.vestacorelabs.kohai

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em

/*
 * The four looks of the site (Material in the Vesta Core Labs blues, Fluent, Nothing, Liquid Glass), light and dark,
 * with the colors, corners and fonts of the site's CSS (client/template.html: .light/.dark, .fluent, .nothing, .liquid).
 * The background is plain (no lines and no glass behind the panels.
 * The look and the light or dark mode are the ones kept in the account, so the app and the site look the same.
 */

val Blue = Color(0xFF0053C5)
val Deep = Color(0xFF0B4CB0)
val Navy = Color(0xFF0E2A47)
val Ice = Color(0xFFF1FAFF)
val Sky = Color(0xFFA8D4F0)

val Plex = FontFamily(
    Font(R.font.plex_regular, FontWeight.Normal), Font(R.font.plex_medium, FontWeight.Medium),
    Font(R.font.plex_semibold, FontWeight.SemiBold), Font(R.font.plex_bold, FontWeight.Bold),
)
val Heebo = FontFamily(
    Font(R.font.heebo_regular, FontWeight.Normal), Font(R.font.heebo_medium, FontWeight.Medium),
    Font(R.font.heebo_semibold, FontWeight.SemiBold), Font(R.font.heebo_bold, FontWeight.Bold),
)
/** Nothing's dotted numbers. */
val Doto = FontFamily(Font(R.font.doto_bold, FontWeight.ExtraBold))

data class Look(
    val name: String, val dark: Boolean,
    val bg: Color, val surface: Color, val surface2: Color, val text: Color, val muted: Color, val line: Color,
    val primary: Color, val onPrimary: Color, val tonal: Color, val onTonal: Color,
    val ok: Color, val okBg: Color, val warn: Color, val warnBg: Color,
    val r: Dp, val rs: Dp, val rSearch: Dp, val font: FontFamily,
    /** an opaque color for the bars, the menu, windows and fields (panels are glass over the background) */
    val solid: Color = Color.White,
    /** chip and tab "on": filled with the text color (Nothing) instead of the primary */
    val inkOn: Boolean = false,
    /** the bottom bar floats as a pill, the new-post button is round (Liquid Glass) */
    val floating: Boolean = false,
    /** a colored edge on the start side of each post card, by type (Fluent) */
    val edge: Boolean = false,
    /** outlined avatars and step numbers, dotted numbers (Nothing) */
    val outlined: Boolean = false,
) {
    /** The small colored mark of each type, as on the site's cards. */
    fun typeColor(t: String): Color = when (t) {
        "issue" -> if (dark) Color(0xFFF2B27A) else Color(0xFFB4690E)
        "question" -> if (dark) Color(0xFF4FD1B5) else Color(0xFF13806B)
        "file" -> if (dark) Color(0xFFFF8F80) else Color(0xFFC2402F)
        else -> primary
    }
    val numFont: FontFamily get() = if (outlined) Doto else font
}

private fun material(dark: Boolean) = if (!dark) Look("material", false,
    bg = Color(0xFFEAF3FC), surface = Color(0xBDFFFFFF), surface2 = Color(0xFFF4F8FD), solid = Color.White, text = Navy, muted = Color(0xFF4D6480),
    line = Color(0x210B4CB0), primary = Deep, onPrimary = Color.White, tonal = Color(0xFFDCEBFA), onTonal = Color(0xFF0B3C8A),
    ok = Color(0xFF17804F), okBg = Color(0xFFE3F4EA), warn = Color(0xFF9A4F0B), warnBg = Color(0xFFFCEFE1),
    r = 16.dp, rs = 10.dp, rSearch = 12.dp, font = Plex)
else Look("material", true,
    bg = Color(0xFF0A111D), surface = Color(0xB30D1626), surface2 = Color(0xFF132036), solid = Color(0xFF0F1A2C), text = Color(0xFFE8EDF2), muted = Color(0xFF93A5BD),
    line = Color(0x1FA8D4F0), primary = Sky, onPrimary = Color(0xFF0A1F44), tonal = Color(0xFF12305E), onTonal = Color(0xFFDCEBFA),
    ok = Color(0xFF6FD3A0), okBg = Color(0x1F6FD3A0), warn = Color(0xFFF2B27A), warnBg = Color(0x1FF2B27A),
    r = 16.dp, rs = 10.dp, rSearch = 12.dp, font = Plex)

private fun fluent(dark: Boolean) = material(dark).copy(name = "fluent", r = 10.dp, rs = 6.dp, rSearch = 6.dp, font = Heebo, edge = true,
    surface = if (dark) Color(0xC720242C) else Color(0xC7FFFFFF), solid = if (dark) Color(0xFF20242C) else Color.White)

// Nothing, from the site's computed values: black or off-white, a dot grid, a blue glow at the top corner and an
// amber one at the bottom, thin grey frames, white-on-black (or black-on-white) selection, outlined avatars, Doto numbers.
private fun nothing(dark: Boolean) = if (!dark) material(false).copy(name = "nothing", bg = Color(0xFFF4F4F2), surface = Color(0xBFFFFFFF), solid = Color.White,
    surface2 = Color(0xFFF4F4F2), text = Navy, muted = Color(0xFF4D6480), line = Color(0xFFD4D4D0), primary = Color(0xFF0B4CB0), onPrimary = Color.White,
    tonal = Navy, onTonal = Color.White, r = 20.dp, rs = 30.dp, rSearch = 30.dp, font = Heebo, inkOn = true, outlined = true)
else material(true).copy(name = "nothing", bg = Color.Black, surface = Color(0xB80A0A0A), solid = Color(0xFF0A0A0A), surface2 = Color(0xFF141414),
    text = Color(0xFFE8EDF2), muted = Color(0xFF93A5BD), line = Color(0xFF2C2C2C), primary = Sky, onPrimary = Color.Black,
    tonal = Color(0xFFF2F2F2), onTonal = Color.Black, r = 20.dp, rs = 30.dp, rSearch = 30.dp, font = Heebo, inkOn = true, outlined = true)

private fun liquid(dark: Boolean) = if (!dark) material(false).copy(name = "liquid", bg = Color(0xFFEEF5FB), surface = Color(0x80FFFFFF), solid = Color(0xFFF4F9FE),
    surface2 = Color(0xB3FFFFFF), muted = Color(0xFF4A5F78), line = Color(0x14000000), primary = Blue, onPrimary = Color.White,
    tonal = Color.White, onTonal = Blue, r = 24.dp, rs = 16.dp, rSearch = 16.dp, floating = true)
else material(true).copy(name = "liquid", bg = Color(0xFF0A0E14), surface = Color(0x17FFFFFF), solid = Color(0xFF141C28), surface2 = Color(0x24FFFFFF),
    text = Ice, muted = Color(0xFFA9B6C2), line = Color(0x2EFFFFFF), primary = Sky, onPrimary = Color(0xFF0A1F44),
    tonal = Color(0x29FFFFFF), onTonal = Color.White, r = 24.dp, rs = 16.dp, rSearch = 16.dp, floating = true)

fun lookFor(theme: String, dark: Boolean): Look = when (theme) {
    "fluent" -> fluent(dark); "nothing" -> nothing(dark); "liquid" -> liquid(dark); else -> material(dark)
}

/** The site's names of the looks. */
val LOOKS = listOf("material" to "Material", "fluent" to "Fluent", "nothing" to "Nothing", "liquid" to "Liquid Glass")

val LocalLook = staticCompositionLocalOf { material(false) }

private fun typo(f: FontFamily, wide: Boolean = false): Typography {
    val b = Typography()
    // lines broken as a paragraph (balanced, no single word left on the last line) and titles balanced too (with wide spacing (accessibility), a third more between lines and a little between letters
    fun TextStyle.f() = copy(fontFamily = f, lineBreak = LineBreak.Paragraph).let { t ->
        if (!wide) t else t.copy(letterSpacing = 0.03.em, lineHeight = if (t.lineHeight.isSp) (t.lineHeight.value * 1.3f).sp else t.lineHeight) }
    fun TextStyle.h() = copy(lineBreak = LineBreak.Heading)
    return Typography(
        displayLarge = b.displayLarge.f(), displayMedium = b.displayMedium.f(), displaySmall = b.displaySmall.f(),
        headlineLarge = b.headlineLarge.f().h(), headlineMedium = b.headlineMedium.f().h(),
        headlineSmall = b.headlineSmall.f().h().copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
        titleLarge = b.titleLarge.f().h().copy(fontWeight = FontWeight.SemiBold), titleMedium = b.titleMedium.f().h().copy(fontWeight = FontWeight.SemiBold),
        titleSmall = b.titleSmall.f().h().copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = b.bodyLarge.f().copy(fontSize = 15.sp, lineHeight = 23.sp), bodyMedium = b.bodyMedium.f().copy(fontSize = 14.sp, lineHeight = 21.sp),
        // the small sizes kept Material's line (16 sp) under a larger letter: Hebrew letters were cut at the top; a line of about 1.4 of the letter, as the larger sizes have
        bodySmall = b.bodySmall.f().copy(fontSize = 13.sp, lineHeight = 19.sp), labelLarge = b.labelLarge.f().copy(fontWeight = FontWeight.SemiBold),
        labelMedium = b.labelMedium.f().copy(fontSize = 12.5.sp, lineHeight = 18.sp), labelSmall = b.labelSmall.f().copy(fontSize = 12.sp, lineHeight = 17.sp),
    )
}

/** theme: material, fluent, nothing or liquid. mode: device (or system), light or dark. */
@Composable
fun KohaiTheme(theme: String = "material", mode: String = "device", content: @Composable () -> Unit) {
    val dark = when (mode) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    // the person's accessibility choices (My settings > Accessibility), as on the site: contrast, spacing, plain font
    val me = Repo.meUser()
    val hc = a11y(me, "hc") == "on"; val wide = a11y(me, "sp") == "w"; val plain = a11y(me, "ff") == "on"
    val k0 = lookFor(theme, dark)
    val k = if (!hc) k0 else k0.copy(surface = k0.solid, surface2 = k0.solid, muted = k0.text, line = k0.text.copy(alpha = .75f))
    val cs = if (dark) darkColorScheme(
        primary = k.primary, onPrimary = k.onPrimary, primaryContainer = k.tonal, onPrimaryContainer = k.onTonal,
        secondary = k.primary, onSecondary = k.onPrimary, secondaryContainer = k.tonal, onSecondaryContainer = k.onTonal,
        background = k.bg, onBackground = k.text, surface = k.solid, onSurface = k.text, surfaceVariant = k.surface2, onSurfaceVariant = k.muted,
        surfaceContainer = k.solid, surfaceContainerLow = k.solid, surfaceContainerHigh = k.solid, surfaceContainerHighest = k.solid,
        surfaceContainerLowest = k.solid, outline = k.line, outlineVariant = k.line, error = Color(0xFFFFB4AB))
    else lightColorScheme(
        primary = k.primary, onPrimary = k.onPrimary, primaryContainer = k.tonal, onPrimaryContainer = k.onTonal,
        secondary = k.primary, onSecondary = k.onPrimary, secondaryContainer = k.tonal, onSecondaryContainer = k.onTonal,
        background = k.bg, onBackground = k.text, surface = k.solid, onSurface = k.text, surfaceVariant = k.surface2, onSurfaceVariant = k.muted,
        surfaceContainer = k.solid, surfaceContainerLow = k.solid, surfaceContainerHigh = k.solid, surfaceContainerHighest = k.solid,
        surfaceContainerLowest = k.solid, outline = k.line, outlineVariant = k.line, error = Color(0xFFB3261E))
    val shapes = Shapes(small = RoundedCornerShape(k.rs), medium = RoundedCornerShape(k.r), large = RoundedCornerShape(k.r),
        extraSmall = RoundedCornerShape(k.rs), extraLarge = RoundedCornerShape(k.r + 4.dp))
    CompositionLocalProvider(LocalLook provides k) {
        val ty = typo(if (plain) FontFamily.SansSerif else k.font, wide).let { t -> if (!wide) t else t.copy(
            bodyLarge = t.bodyLarge.copy(lineHeight = 30.sp), bodyMedium = t.bodyMedium.copy(lineHeight = 27.sp), bodySmall = t.bodySmall.copy(lineHeight = 22.sp)) }
        MaterialTheme(colorScheme = cs, shapes = shapes, typography = ty, content = content)
    }
}

/** Green and orange only when they mean something (done, open), from the look. */
val Ok: Color @Composable get() = LocalLook.current.ok
val Warn: Color @Composable get() = LocalLook.current.warn


/**
 * The background of the look, drawn like the site's CSS: the base gradient with fine diagonal lines at 115 degrees and
 * three brighter lines (Material, Fluent, Nothing), or colored light behind the glass (Liquid Glass).
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.lookBackground(k: Look) {
    val w = size.width; val h = size.height
    if (k.name == "liquid") {
        drawRect(k.bg)
        val far = kotlin.math.sqrt(w * w + h * h)
        val spots = if (!k.dark) listOf(Triple(.85f to .08f, Color(0xFF7FB8EC), .40f), Triple(.10f to .35f, Color(0xFFD4EBFB), .38f), Triple(.70f to .75f, Sky, .42f))
        else listOf(Triple(.85f to .08f, Color(0xBF0053C5), .40f), Triple(.10f to .35f, Color(0x40A8D4F0), .38f), Triple(.70f to .75f, Color(0x990B4CB0), .42f))
        spots.forEach { (at, c, r) ->
            val center = androidx.compose.ui.geometry.Offset(w * at.first, h * at.second)
            drawRect(androidx.compose.ui.graphics.Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), center, far * r))
        }
        return
    }
    if (k.name == "nothing") {
        drawRect(k.bg)
        // .app::before on the site: radial-gradient(700px 500px at 90% 0%), radial-gradient(600px 400px at 0% 100%), dots every 14px
        fun glow(cx: Float, cy: Float, rw: Float, rh: Float, c: Color) {
            val sc = rh / rw
            scale(1f, sc, androidx.compose.ui.geometry.Offset(cx, cy)) {
                drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(0f to c, .6f to c.copy(alpha = 0f), center = androidx.compose.ui.geometry.Offset(cx, cy), radius = rw),
                    radius = rw, center = androidx.compose.ui.geometry.Offset(cx, cy))
            }
        }
        glow(w * .9f, 0f, 700.dp.toPx(), 500.dp.toPx(), if (k.dark) Color(0x8C0B4CB0) else Color(0xCCA8D4F0))
        glow(0f, h, 600.dp.toPx(), 400.dp.toPx(), if (k.dark) Color(0x40E2B04A) else Color(0x59E2B04A))
        val dot = if (k.dark) Color(0x14FFFFFF) else Color(0x17000000)
        val gap = 14.dp.toPx(); val rad = 1.dp.toPx()
        var y = gap / 2
        while (y < h) { var x = gap / 2; while (x < w) { drawCircle(dot, rad, androidx.compose.ui.geometry.Offset(x, y)); x += gap }; y += gap }
        return
    }
    val base = when {
        k.dark -> listOf(Color(0xFF0A0E14), Color(0xFF0A1428), Color(0xFF0B2A5E))
        else -> listOf(Color(0xFFF7FBFF), Color(0xFFEAF3FC), Color(0xFFD3E6F7))
    }
    // CSS 165deg / 160deg: from the top, slightly to the side
    drawRect(androidx.compose.ui.graphics.Brush.linearGradient(base, androidx.compose.ui.geometry.Offset(w * .35f, 0f), androidx.compose.ui.geometry.Offset(w * .65f, h)))
    val ln = if (k.dark) Color(0x0DA8D4F0) else Color(0x120B4CB0)
    val glow = if (k.dark) Color(0x736EAFFF) else Color(0x470053C5)
    val glow2 = if (k.dark) Color(0x33A8D4F0) else Color(0x240053C5)
    // the gradient runs along (sin 115, -cos 115) with y down; the lines are across it
    val dx = 0.906f; val dy = 0.423f
    val px = -dy; val py = dx
    val len = w * dx + h * dy
    val cx = w / 2; val cy = h / 2
    val reach = len + h + w
    fun line(t: Float, c: Color, width: Float) {
        val ox = cx + dx * (t - len / 2); val oy = cy + dy * (t - len / 2)
        drawLine(c, androidx.compose.ui.geometry.Offset(ox - px * reach, oy - py * reach), androidx.compose.ui.geometry.Offset(ox + px * reach, oy + py * reach), width)
    }
    val step = 58.dp.toPx()
    var t = 0f
    while (t <= len) { line(t, ln, 1.dp.toPx()); t += step }
    line(len * .6432f, glow, len * .0035f)
    line(len * .7122f, glow2, len * .0025f)
    line(len * .182f, glow2, len * .002f)
}
