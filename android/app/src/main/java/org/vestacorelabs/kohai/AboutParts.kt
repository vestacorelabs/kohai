package org.vestacorelabs.kohai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.PhoneMissed
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/*
 * The parts of the site's About that the app's page did not have (template.html: siteAbout; overview_block.js: the day in
 * the field): how it started with the "before and after" drawing, a day in the field, what is inside, and how it is
 * built. The texts are the site's (about.*). An organization only: a public network has an About of its own.
 */

@Composable
private fun P(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content), color = LocalLook.current.text)

@Composable
fun AboutStory(st: AppState) {
    val k = LocalLook.current
    val me = Repo.meUser()
    // the guide in the drawing: the demo's first guide, or the first post of the organization that I can read
    val g = Repo.post("g1") ?: Repo.posts().firstOrNull { !it.optBoolean("public") && !Repo.trashed(it.optString("id")) && (me == null || canSeePost(me, it)) }
    Panel {
        PanelTitle(T["s.about.h1"])
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            P(T["s.about.p1"]); P(T["s.about.p2"]); P(T["s.about.p3"])
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).border(1.dp, k.line, RoundedCornerShape(k.rs)).background(k.surface2).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(T["s.about.before"], style = MaterialTheme.typography.labelLarge, color = k.muted)
                repeat(3) { Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Outlined.PhoneMissed, null, tint = k.warn, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                    Column { Text(T["s.about.senior"], style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                        Text(T["s.about.call"], style = MaterialTheme.typography.bodySmall, color = k.muted) } } }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).coverPaint("lines").padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(T["s.about.after"], style = MaterialTheme.typography.labelLarge, color = Color(0xD9FFFFFF))
                Text(T["s.about.msg"], style = MaterialTheme.typography.bodyMedium, color = Color.White,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x33FFFFFF)).padding(horizontal = 10.dp, vertical = 7.dp))
                if (g != null) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).clickable { st.go(Screen.Post(g.optString("id"))) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = Color(0xFF0B4CB0)); Spacer(Modifier.width(10.dp))
                    Column { Text(g.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = Color(0xFF0E2A47), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(T["s.p.saved", "n" to savedN(g)], style = MaterialTheme.typography.bodySmall, color = Color(0xFF4A5E75)) }
                }
            }
        }
    }
}

@Composable
fun AboutDay() {
    val k = LocalLook.current
    Panel {
        PanelTitle(T["s.about.dayT"])
        (1..4).forEach { n ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(k.primary), contentAlignment = Alignment.Center) {
                    Text("$n", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.onPrimary) }
                Spacer(Modifier.width(10.dp))
                Column { Text(T["s.about.d${n}t"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                    Text(T["s.about.d$n"], style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.muted) }
            }
        }
    }
}

@Composable
fun AboutInside() {
    val k = LocalLook.current
    Panel {
        PanelTitle(T["s.about.what"])
        listOf(Icons.AutoMirrored.Outlined.MenuBook, Icons.Outlined.CallEnd, Icons.Outlined.School, Icons.Outlined.QrCode2, Icons.Outlined.Forum, Icons.Outlined.Public, Icons.Outlined.Visibility, Icons.Outlined.Shield)
            .forEachIndexed { i, icon -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                Icon(icon, null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                Text(T["s.about.w${i + 1}"], style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.text) } }
    }
    Panel {
        PanelTitle(T["s.about.howT"])
        listOf(Icons.Outlined.Business to "b1", Icons.Outlined.Link to "b2", Icons.Outlined.AdminPanelSettings to "b3", Icons.Outlined.Dns to "b4", Icons.Outlined.Translate to "b5", Icons.Outlined.History to "b6")
            .forEach { (icon, key) -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                Icon(icon, null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                Column { Text(T["s.about.${key}t"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                    Text(T["s.about.$key"], style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.muted) } } }
    }
}
