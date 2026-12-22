package org.vestacorelabs.kohai

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/**
 * The privacy notice, drawn by the app.
 * The same sections as under the site's sign-in: who is responsible, what is kept and why, whether giving the data is
 * required, and whom to ask. The organization's details come from /api/privacy, open before signing in.
 */
@Composable
fun PrivacyPage(st: AppState) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    var p by remember { mutableStateOf<JSONObject?>(null) }
    var off by remember { mutableStateOf(false) }
    // a public network, before signing in too: the server says its kind
    var pub by remember { mutableStateOf(Repo.isPublic) }
    LaunchedEffect(Unit) {
        val r = st.io { Net.get("/api/privacy") }.getOrNull()
        if (r?.ok == true && r.json != null) p = r.json else off = true
        if (!pub) pub = st.io { Net.get("/api/kind") }.getOrNull()?.json?.optString("kind") == "public"
    }
    fun v(key: String) = p?.optString(key).orEmpty()
    // signed in: the organization's details from the data too (the system administrator's email when no contact was set)
    val orgName = p?.optJSONObject("org")?.let { it.optString(T.lang).ifEmpty { it.optString("en") } }?.ifEmpty { null } ?: Repo.orgName(T.lang)
    val admin = Repo.list("assign").firstOrNull { it.optString("role") == "sys_admin" }?.let { Repo.user(it.optString("user"))?.optString("email") }.orEmpty()
    fun open(u: String) = try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) } catch (_: Exception) {}
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (pub) PublicWarn()
        if (off) Panel(tone = k.warnBg) { Text(T["pv.off"], color = k.warn, style = MaterialTheme.typography.bodyMedium) }
        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                @Composable fun Sec(title: String, body: @Composable () -> Unit) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = k.text); body()
                    }
                }
                @Composable fun Para(t: String) = Text(t, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = k.text)
                Sec(T["pv.who"]) { Para(v("privacyOwner").ifEmpty { orgName }.ifEmpty { if (p == null && !off) T["pv.loading"] else "" }) }
                HorizontalDivider(color = k.line)
                (if (T.rtl) PrivacyText.HE else PrivacyText.EN).forEach { (a, b) -> Sec(a) { Para(b) } }
                HorizontalDivider(color = k.line)
                Sec(T["pv.must"]) { Para(v("privacyDuty").ifEmpty { T["pv.dutyDef"] }) }
                Sec(T["pv.contact"]) {
                    val who = listOf(v("privacyRole"), v("privacyName")).filter { it.isNotEmpty() }.joinToString(", ")
                    val mail = v("privacyContact").ifEmpty { admin }
                    if (who.isNotEmpty()) Para(who)
                    if (mail.isNotEmpty()) Text(mail, color = k.primary, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr,
                        textDecoration = TextDecoration.Underline), modifier = Modifier.clickable { open("mailto:$mail") }.padding(vertical = 4.dp))
                    v("privacyPhone").takeIf { it.isNotEmpty() }?.let { ph -> Text(ph, color = k.primary, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr,
                        textDecoration = TextDecoration.Underline), modifier = Modifier.clickable { open("tel:$ph") }.padding(vertical = 4.dp)) }
                    if (who.isEmpty() && mail.isEmpty()) Para(T["pv.fallback"])
                }
                v("privacyUrl").takeIf { it.startsWith("https://") }?.let { u ->
                    Text(T["pv.full"], color = k.primary, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline),
                        modifier = Modifier.fillMaxWidth().clickable { open(u) }.padding(vertical = 6.dp))
                }
            }
        }
    }
}
