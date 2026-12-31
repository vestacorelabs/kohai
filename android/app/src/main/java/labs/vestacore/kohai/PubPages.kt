package labs.vestacore.kohai

import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.SwapHoriz
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChecklistRtl
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MobileOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.SecureRandom
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.unit.Dp
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Person

/* A public network's own pages.
   People from different places, not units of one employer: the home is one stream with the writer in front of each
   post and what waits for help first; the profile is "what people see about you", my posts, the account; People is
   the few who manage, then the members, found by name or by field. The same parts in the same order as the site. */

private fun cnt(n: Int) = when (n) { 0 -> T["pab.n0"]; 1 -> T["pab.n1"]; else -> T["pab.n", "n" to n] }
fun fieldIcon(c: JSONObject?) = catIcon(c?.optString("icon").orEmpty().ifEmpty { c?.optString("i").orEmpty() })
private fun isAnon(p: JSONObject) = p.optInt("anon") == 1 || p.optBoolean("anon")
fun pubOpen(p: JSONObject): Boolean = when (p.optString("type")) {
    "question" -> Repo.D.optJSONObject("accept")?.optString(p.optString("id")).orEmpty().let { it.isEmpty() || it == "null" }
    "issue" -> !p.optBoolean("fixed")
    else -> false
}

@Composable
private fun Small(text: String, modifier: Modifier = Modifier, lines: Int = 2) =
    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = LocalLook.current.muted, modifier = modifier, maxLines = lines, overflow = TextOverflow.Ellipsis)

/** The writer's picture: the first letter, or a plain person for a post without a name. */
@Composable
private fun Who(name: String, anon: Boolean, size: Dp = 38.dp) {
    val k = LocalLook.current
    if (anon) Box(Modifier.size(size).clip(CircleShape).background(k.tonal), contentAlignment = Alignment.Center) {
        Icon(Icons.Outlined.Person, null, tint = k.muted, modifier = Modifier.size(size * .55f)) }
    else Avatar(name, size)
}

/** The heading of the public home: the field that is open with its symbol, or the network's name. */
@Composable
fun PubHomeHead(cat: String, inField: Int) {
    val k = LocalLook.current
    val f = Repo.fields().firstOrNull { it.optString("id") == cat }
    val net = Repo.orgName(T.lang).takeIf { it.isNotBlank() && it != "Kohai" } ?: T["public"]
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (f != null) Icon(fieldIcon(f), null, tint = k.primary, modifier = Modifier.size(26.dp))
            Text(f?.let { Repo.name(it, T.lang) } ?: net, style = MaterialTheme.typography.headlineSmall.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Small(if (f != null) cnt(inField) else T["pub.sub"])
    }
}

/** What waits for help: questions without an answer that worked and issues not solved, side by side. */
@Composable
fun PubHelpStrip(open: List<JSONObject>, go: (String) -> Unit) {
    val k = LocalLook.current
    val shape = RoundedCornerShape(k.r)
    Column(Modifier.fillMaxWidth().clip(shape).background(k.tonal.copy(alpha = .45f)).border(1.dp, k.line, shape).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Outlined.HelpOutline, null, tint = k.primary, modifier = Modifier.size(19.dp))
            Text(T["r32.helpN", "n" to open.size], style = MaterialTheme.typography.titleSmall, color = k.text)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(open, key = { "h:" + it.optString("id") }) { p ->
                val inner = RoundedCornerShape(12.dp)
                val n = if (p.optString("type") == "question") Repo.answers(p.optString("id")).size else -1
                Row(Modifier.width(264.dp).heightIn(min = 62.dp).clip(inner).background(k.surface).border(1.dp, k.line, inner).clickable { go(p.optString("id")) }.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(typeIcon(p.optString("type")), null, tint = k.typeColor(p.optString("type")), modifier = Modifier.size(19.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(p.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Small(Repo.byOf(p) + "   " + (if (n < 0) T["s.p.open"] else if (n > 0) T["s.p.answers", "n" to n] else T["s.p.waiting"]), lines = 1)
                    }
                }
            }
        }
    }
}

/** One post of the stream: the writer first, then the title and what is special to the type. Rows share one sheet. */
@Composable
fun PubPostRow(p: JSONObject, first: Boolean, last: Boolean, open: () -> Unit) {
    val k = LocalLook.current
    val type = p.optString("type"); val id = p.optString("id")
    val anon = isAnon(p); val who = Repo.byOf(p)
    val shape = RoundedCornerShape(if (first) k.r else 0.dp, if (first) k.r else 0.dp, if (last) k.r else 0.dp, if (last) k.r else 0.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(k.surface).clickable { open() }) {
        if (!first) Box(Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(1.dp).background(k.line))
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Who(who, anon || who == T["pv.anonName"])
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(who, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Text(Repo.dshow(p.optString("d")), style = MaterialTheme.typography.labelMedium.copy(fontFamily = k.numFont), color = k.muted, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                    if (Repo.marked(id)) Icon(Icons.Filled.Bookmark, T["post.saved"], tint = k.primary, modifier = Modifier.size(17.dp))
                    TypeMark(type)
                }
                Repo.whoLine(p).takeIf { it.isNotEmpty() }?.let { Small(it, lines = 1) }
                Text(p.optString("title"), style = MaterialTheme.typography.titleMedium.copy(textDirection = Auto), color = k.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                p.optJSONArray("pics")?.optString(0)?.takeIf { it.isNotEmpty() }?.let { Pic(it, Modifier.padding(top = 2.dp), maxPx = 900) }
                val savedN = p.optInt("saved") + (Repo.D.optJSONObject("solved")?.optInt(id) ?: 0).coerceIn(0, 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (type) {
                        "issue" -> Text(if (p.optBoolean("fixed")) T["s.p.fixed"] else T["s.p.open"], style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (p.optBoolean("fixed")) k.ok else k.warn)
                        "question" -> Repo.answers(id).size.let { n -> Text(if (n > 0) T["s.p.answers", "n" to n] else T["s.p.waiting"], style = MaterialTheme.typography.labelMedium, color = if (n > 0) k.primary else k.muted) }
                        "guide" -> Text(T["post.steps", "n" to (p.optJSONArray("steps")?.length() ?: 0)], style = MaterialTheme.typography.labelMedium, color = k.muted)
                        else -> {}
                    }
                    if (savedN > 0 && (type == "guide" || (type == "issue" && p.optBoolean("fixed"))))
                        Text(T["s.p.saved", "n" to savedN], style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = k.ok,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(k.okBg).padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
        }
    }
}

/** The profile of a public network: what people see about me (with the preview), my posts, the account. */
@Composable
fun PubMeTab(st: AppState) {
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val u = Repo.meUser() ?: return
    val name = u.optString("display")
    val posts = Repo.posts().filter { it.optString("byId") == u.optString("id") || it.optString("uid") == u.optString("id") || it.optString("by") == name }
    val saved = Repo.posts().count { Repo.marked(it.optString("id")) }
    val answers = Repo.D.optJSONObject("answers")?.let { o -> o.keys().asSequence().sumOf { pid -> o.optJSONArray(pid)?.let { a -> (0 until a.length()).count { a.optJSONObject(it)?.optString("by") == name } } ?: 0 } } ?: 0
    val comments = Repo.D.optJSONObject("comments")?.let { o -> o.keys().asSequence().sumOf { pid -> o.optJSONArray(pid)?.let { a -> (0 until a.length()).count { a.optJSONArray(it)?.optString(0) == name } } ?: 0 } } ?: 0
    var role by remember(u.optString("role")) { mutableStateOf(u.optString("role")) }
    var company by remember(u.optString("company")) { mutableStateOf(u.optString("company")) }
    var field by remember(u.optString("field")) { mutableStateOf(u.optString("field")) }
    val fields = Repo.fields()
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll("tab:me")).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // the cover, as on the site's profile (a public network has it too), over the name
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.r))) { ProfileCover(st, u) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(name, 52.dp)
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleLarge.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Small(listOf(u.optString("role"), u.optString("company")).filter { it.isNotEmpty() }.joinToString(", "))
            }
        }
        // what people see about me: the three details, and the line that appears next to my posts
        Panel {
            PanelTitle(T["pv.title"], Icons.Outlined.Visibility)
            JobField(role, T["s.me.jobTitle"], Modifier.fillMaxWidth()) { t, _ -> role = t }
            OutlinedTextField(company, { company = it.take(80) }, label = { Text(T["s.join.company"]) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
            if (fields.isNotEmpty()) {
                Text(T["s.me.field"], style = MaterialTheme.typography.labelLarge, color = k.text, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    fields.forEach { f -> val id = f.optString("id"); KChip(Repo.name(f, T.lang), field == id, icon = fieldIcon(f)) { field = id } } }
            }
            val changed = role.trim() != u.optString("role") || company.trim() != u.optString("company") || field != u.optString("field")
            if (changed) KButton({
                scope.launch {
                    val r = st.io { Repo.setMine("role", role.trim()); Repo.setMine("company", company.trim()); Repo.setMine("field", field) }.getOrNull(); st.changed()
                    st.snack.showSnackbar(if (r?.ok == true) T["set.saved"] else T["err", "e" to (r?.err() ?: T["srv.off"])])
                }
            }, Modifier.padding(top = 10.dp)) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["x.save"]) }
            Small(T["pv.preview"], Modifier.padding(top = 14.dp, bottom = 6.dp))
            val sample = JSONObject().put("id", "preview").put("type", "guide").put("by", name).put("role", role.trim()).put("company", company.trim())
                .put("d", Repo.today()).put("title", T["s.pv.sampleT"]).put("steps", org.json.JSONArray().put(1).put(2).put(3))
            Box(Modifier.border(1.dp, k.line, RoundedCornerShape(k.r))) { PubPostRow(sample, first = true, last = true) {} }
        }
        // my posts, with the numbers in one line
        Panel {
            PanelTitle(T["s.me.mine"], Icons.Outlined.EditNote)
            Small(T["r32.count", "a" to posts.size, "b" to answers, "c" to comments, "d" to saved])
            if (posts.isEmpty()) Small(T["s.pf.noPosts"], Modifier.padding(top = 6.dp))
            posts.take(30).forEach { p ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).clickable { st.go(Screen.Post(p.optString("id"))) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TypeTile(p.optString("type"), 28.dp); Spacer(Modifier.width(10.dp))
                    Text(p.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = Side)
                }
            }
        }
        // the account: the email, what it may do beyond a member, the link to an organization
        Panel {
            PanelTitle(T["r32.acct"], Icons.Outlined.ManageAccounts)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(T["s.pf.mail"], color = k.muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(.3f))
                Text(u.optString("email"), color = k.text, modifier = Modifier.weight(.7f), textAlign = if (T.rtl) TextAlign.Right else TextAlign.Left,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, textDirection = TextDirection.Ltr))
            }
            Small(T["r10.pubDet"], lines = 3)
            Repo.list("assign").filter { it.optString("user") == Repo.me && it.optString("role") != "member" }.forEach { a ->
                val rid = a.optString("role")
                HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 10.dp))
                Text(roleName(Repo.list("roles").firstOrNull { it.optString("id") == rid }, rid), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text)
                Small(T["pf.where.org"]); if (rid in listOf("editor", "sys_admin")) Small(T["pf.what.$rid"], lines = 3)
            }
            val org = Twin.org; val linked = u.optJSONObject("orglink") != null
            if (org != null || linked) {
                HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 10.dp))
                Text(T["pn.orgT"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                if (linked) Small(T["s.pn.orgLine"])
                org?.optString("name")?.takeIf { it.isNotEmpty() }?.let { Small(it) }
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (org != null) KButton({ scope.launch { st.goOrg() } }) { Icon(Icons.Outlined.SwapHoriz, null); Spacer(Modifier.width(6.dp)); Text(T["s.pn.backOrg"]) }
                    if (linked) KOutlined({ scope.launch { st.unlink() } }) { Icon(Icons.Outlined.LinkOff, null); Spacer(Modifier.width(6.dp)); Text(T["s.pn.unlink"]) }
                }
            } else {
                HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 10.dp))
                Text(T["pn.orgT"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                Small(T["pn.orgNone"], lines = 4)
            }
        }
    }
}

/** People of a public network: who manages on top, then the members; found by name, company, job title or field. */
@Composable
fun PubPeoplePage(st: AppState) {
    val k = LocalLook.current
    var q by remember { mutableStateOf("") }
    var field by remember { mutableStateOf("") }
    val roles = Repo.list("roles")
    // someone who shows no name is not listed for members, like the site (server)
    val all = Repo.list("users").filter { !it.optBoolean("del") && !(it.has("shown") && it.optString("shown").isEmpty()) }
    val posts = Repo.posts()
    fun extra(u: JSONObject) = Repo.list("assign").filter { a -> a.optString("user") == u.optString("id") && a.optString("role") != "member" }
        .mapNotNull { a -> roles.firstOrNull { it.optString("id") == a.optString("role") }?.let { Repo.name(it, T.lang) } }.distinct()
    val shown = all.filter { u -> (field.isEmpty() || u.optString("field") == field) &&
        (q.isBlank() || (listOf("role", "company", "email").map { u.optString(it) } + Repo.seen(u.optString("display"))).any { it.contains(q.trim(), true) }) }.sortedBy { Repo.seen(it.optString("display")) }
    val staff = shown.filter { extra(it).isNotEmpty() }; val members = shown.filter { extra(it).isEmpty() }
    val used = Repo.fields().filter { f -> all.any { it.optString("field") == f.optString("id") } }
    @Composable fun Person(u: JSONObject, first: Boolean, last: Boolean) {
        val shape = RoundedCornerShape(if (first) k.r else 0.dp, if (first) k.r else 0.dp, if (last) k.r else 0.dp, if (last) k.r else 0.dp)
        val f = Repo.fields().firstOrNull { it.optString("id") == u.optString("field") }
        val n = posts.count { it.optString("byId") == u.optString("id") || it.optString("by") == u.optString("display") }
        Column(Modifier.fillMaxWidth().clip(shape).background(k.surface).clickable { st.go(Screen.Page("person", u.optString("id"))) }) {
            if (!first) Box(Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(1.dp).background(k.line))
            Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(u.optString("display"), 38.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(Repo.seen(u.optString("display")), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        extra(u).forEach { r -> Text(r, style = MaterialTheme.typography.labelSmall, color = k.primary, maxLines = 1,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(k.primary.copy(alpha = .12f)).padding(horizontal = 7.dp, vertical = 2.dp)) }
                    }
                    listOf(u.optString("role"), u.optString("company")).filter { it.isNotEmpty() }.joinToString(", ").takeIf { it.isNotEmpty() }?.let { Small(it, lines = 1) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (f != null) { Icon(fieldIcon(f), null, tint = k.primary, modifier = Modifier.size(15.dp)); Small(Repo.name(f, T.lang), lines = 1); Spacer(Modifier.width(6.dp)) }
                        Small(if (n > 0) cnt(n) else T["r32.noPosts"], lines = 1)
                    }
                    val warn = when { u.optBoolean("blocked") -> T["s.users.blocked"]; u.optBoolean("mustChange") -> T["s.users.pending"]; else -> null }
                    warn?.let { Text(it, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = k.warn) }
                }
                Icon(Icons.Outlined.Edit, T["s.common.edit"], tint = k.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
    LazyColumn(contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 24.dp)) {
        item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Small(T["lead.people"])
            KButton({ st.go(Screen.Page("person", "new")) }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.PersonAdd, null); Spacer(Modifier.width(6.dp)); Text(T["s.users.add"]) }
            SearchField(q, { q = it }, T["r32.find"])
            if (used.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                KChip(T["r32.allF"], field.isEmpty(), icon = Icons.Rounded.GridView) { field = "" }
                used.forEach { f -> val id = f.optString("id"); KChip(Repo.name(f, T.lang), field == id, icon = fieldIcon(f)) { field = if (field == id) "" else id } }
            }
        } }
        listOf("r32.staff" to staff, "r32.members" to members).forEach { (key, l) ->
            if (l.isNotEmpty()) {
                item(key = key) { Text(T[key] + "  " + l.size, style = MaterialTheme.typography.labelLarge, color = k.muted, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)) }
                items(l.size, key = { "u:" + l[it].optString("id") }) { i -> Person(l[i], i == 0, i == l.size - 1) }
            }
        }
        if (shown.isEmpty()) item { Text(T["r32.none"], color = k.muted, modifier = Modifier.fillMaxWidth().padding(top = 28.dp), textAlign = TextAlign.Center) }
    }
}
