package labs.vestacore.kohai

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/*
 * The profile, as on the site: who I am (name, job title, organization, user name), my roles and units, the job title
 * I edit myself, my details as the organization keeps them, my posts, and my activity. The settings are in My settings.
 */

@Composable
private fun Muted3(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = LocalLook.current.muted, modifier = modifier)

private fun mine(p: JSONObject, u: JSONObject) = p.optString("byId") == u.optString("id") || p.optString("uid") == u.optString("id") ||
    (p.optString("byId").isEmpty() && p.optString("uid").isEmpty() && p.optString("by") == u.optString("display") && u.optString("display").isNotEmpty())

/* One place for each fact.
   The header holds who I am and one row of numbers; "My details" holds what the organization keeps plus the job title;
   "My permissions" says, for each permission, where it holds and what it allows, in full sentences; then my posts.
   The user name, the unit and the post count each appear once. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeTab(st: AppState) {
    if (Repo.isPublic) { PubMeTab(st); return }   // a public network has a profile of its own
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val u = Repo.meUser() ?: return
    val name = u.optString("display")
    val posts = Repo.posts().filter { mine(it, u) }
    val saved = Repo.posts().count { Repo.marked(it.optString("id")) }
    val onb = Repo.D.optJSONObject("onboard")?.has(Repo.me) == true
    val path = if (onb) Repo.myPath() else emptyList()
    val answers = Repo.D.optJSONObject("answers")?.let { o -> o.keys().asSequence().sumOf { pid -> o.optJSONArray(pid)?.let { a -> (0 until a.length()).count { a.optJSONObject(it)?.optString("by") == name } } ?: 0 } } ?: 0
    val comments = Repo.D.optJSONObject("comments")?.let { o -> o.keys().asSequence().sumOf { pid -> o.optJSONArray(pid)?.let { a -> (0 until a.length()).count { a.optJSONArray(it)?.optString(0) == name } } ?: 0 } } ?: 0
    val helped = posts.sumOf { it.optInt("solved") }
    var role by remember(u.optString("role")) { mutableStateOf(u.optString("role")) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll("tab:me")).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // who I am, and my numbers
        // smaller: the avatar, the name and the numbers
        Panel(pad = PaddingValues(0.dp)) {
          // the cover, as on the site's profile, with the picture standing on its lower edge
          Box(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
              ProfileCover(st, u)
              Box(Modifier.align(Alignment.BottomCenter).offset(y = 28.dp).clip(androidx.compose.foundation.shape.CircleShape).background(k.surface).padding(3.dp)) { ProfilePhoto(st, u, 56.dp) }
          }
          Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp, top = 6.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = MaterialTheme.typography.titleLarge.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                if (!Repo.isPublic) OrgAccountBadge()
                Muted3(listOf(u.optString("role"), u.optString("company").ifEmpty { if (Repo.isPublic) "" else Repo.orgName(T.lang) }).filter { it.isNotEmpty() }.joinToString(", "))
            }
            HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth()) {
                @Composable fun Stat(n: String, label: String, go: (() -> Unit)?) =
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(k.rs)).let { if (go != null) it.clickable(onClick = go) else it }.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(n, style = MaterialTheme.typography.titleMedium.copy(fontFamily = k.numFont), color = if (go != null) k.primary else k.text)
                        Text(label, style = MaterialTheme.typography.labelMedium, color = k.muted, maxLines = 1)
                    }
                Stat("${posts.size}", T["me.posts"], null)
                Stat("$answers", T["s.pf.answers"], null)
                Stat("$comments", T["s.pf.comments"], null)
                Stat("$saved", T["me.saved"]) { st.tab("saved") }
                if (path.isNotEmpty()) Stat("${path.count { Repo.status(it.optString("id")) == "done" }}/${path.size}", T["me.path"]) { st.tab("onb") }
            }
            Muted3(if (helped > 0) T["s.pf.helped", "n" to helped] else T["s.pf.helped0"], Modifier.padding(top = 10.dp).fillMaxWidth())
          }
        }
        // my details: what the organization keeps, and the job title I write myself
        Panel {
            PanelTitle(T["s.pf.details"], Icons.Outlined.Badge)
            @Composable fun Row2(l: String, v: String, ltr: Boolean = false) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(l, color = k.muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(.35f))
                Text(v.ifEmpty { T["s.pf.none"] }, color = if (v.isEmpty()) k.muted else k.text, modifier = Modifier.weight(.65f),
                    textAlign = if (T.rtl) TextAlign.Right else TextAlign.Left,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, textDirection = if (ltr) TextDirection.Ltr else Auto))
            }
            if (!Repo.isPublic) Row2(T["s.pf.user"], u.optString("username"), true)   // back with the details (on a public network people sign in with the email
            Row2(T["s.pf.mail"], u.optString("email"), true)
            u.optString("phone").takeIf { it.isNotEmpty() }?.let { Row2(T["s.pf.phone"], it, true) }
            if (!Repo.isPublic) {
                Row2(T["s.pf.unit"], (u.optJSONArray("units")?.let { a -> (0 until a.length()).map { Repo.unitName(a.optString(it), T.lang) } } ?: emptyList()).joinToString(", "))
                Repo.list("regions").firstOrNull { it.optString("id") == u.optString("region") }?.let { Row2(T["s.pf.region"], Repo.name(it, T.lang)) }
                val admins = Repo.list("users").filter { x -> !x.optBoolean("del") && x.optString("id") != Repo.me && Repo.list("assign").any { it.optString("user") == x.optString("id") && it.optString("role") == "sys_admin" } }
                if (admins.isNotEmpty()) Muted3(T["s.pf.change", "who" to admins.joinToString(", ") { Repo.seen(it.optString("display")) }], Modifier.padding(top = 4.dp))
                HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 10.dp))
                JobField(role, T["s.me.jobTitle"], Modifier.fillMaxWidth()) { t, _ -> role = t }
                Muted3(T["pf.jobH"], Modifier.padding(top = 4.dp))
                if (role.trim() != u.optString("role")) KButton({
                    scope.launch {
                        val r = st.io { Repo.setMine("role", role.trim()) }.getOrNull(); st.changed()
                        st.snack.showSnackbar(if (r?.ok == true) T["set.saved"] else T["err", "e" to (r?.err() ?: T["srv.off"])])
                    }
                }, Modifier.padding(top = 6.dp)) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["x.save"]) }
                if (!Repo.isPublic) MyFieldRow(st, u)   // the field of work, as in the site's profile
            }
        }
        PublicAccountPanel(st, u)
        // my permissions: for each one, where it holds and what it allows
        if (!Repo.isPublic) Panel {
            PanelTitle(T["pf.perms"], Icons.Outlined.Shield)
            Muted3(T["pf.permsH"])
            Repo.list("assign").filter { it.optString("user") == Repo.me }.forEachIndexed { i, a ->
                if (i > 0) HorizontalDivider(color = k.line)
                val rid = a.optString("role")
                val r = Repo.list("roles").firstOrNull { it.optString("id") == rid }
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(roleName(r, rid), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text)
                    Muted3(if (a.optString("scope") == "org") T["pf.where.org"] else T["pf.where.unit", "u" to Repo.unitName(a.optString("scope"), T.lang)])
                    if (rid in listOf("member", "editor", "unit_admin", "sys_admin")) Muted3(T["pf.what.$rid"])
                }
            }
        }
        // my posts
        Panel {
            PanelTitle(T["s.me.mine"], Icons.Outlined.EditNote)
            if (posts.isEmpty()) Muted3(T["s.pf.noPosts"])
            posts.take(30).forEach { p ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).clickable { st.go(Screen.Post(p.optString("id"))) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TypeTile(p.optString("type"), 28.dp); Spacer(Modifier.width(10.dp))
                    Text(p.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = Side)
                }
            }
        }
    }
}

/** A built-in permission keeps its plain name ("עובד", not "חבר") unless the organization renamed it. */
fun roleName(r: JSONObject?, rid: String): String {
    val n = Repo.name(r, T.lang)
    return if (rid == "member" && (n.isEmpty() || n == "חבר" || n == "Member")) T["pf.member"] else n
}

@Composable
private fun Tag(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    val k = LocalLook.current
    Row(Modifier.clip(RoundedCornerShape(k.rs)).background(k.surface2).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, tint = k.muted, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
        Text(text, style = MaterialTheme.typography.labelMedium.copy(textDirection = Auto), color = k.text)
    }
}

// ------------------------------------------------------------ My settings: the parts beyond notifications, password and display

/** What people in the organization see, and whether I am suggested to others (the site's "pv.orgT" group). */
@Composable
fun SeenPanel(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val u = Repo.meUser() ?: return
    val pv = u.optJSONObject("priv") ?: JSONObject()
    val pub = Repo.isPublic
    // a change to the privacy settings, as the site's setMine/setMineMulti('priv', ...)
    fun save(vararg kv: Pair<String, Any>) {
        val nn = JSONObject(((Repo.mineNow("priv") as? JSONObject) ?: JSONObject()).toString())
        kv.forEach { (a, b) -> nn.put(a, b) }
        Repo.showMine("priv", nn)
        scope.launch { val r = st.io { Repo.setMineObj("priv", nn) }.getOrNull(); st.changed(); if (r?.ok != true) st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])]) }
    }
    @Composable fun Sw(title: String, help: String, on: Boolean, set: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                if (help.isNotEmpty()) Muted3(help)
            }
            Switch(on, set, colors = SwitchDefaults.colors(checkedTrackColor = k.primary, checkedThumbColor = k.onPrimary))
        }
    }
    @Composable fun Pick(title: String, help: String, cur: String, keys: List<String>, label: (String) -> String, set: (String) -> Unit) {
        Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
            if (help.isNotEmpty()) Muted3(help)
            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                keys.forEach { key -> KChip(label(key), cur == key) { set(key) } } }
        }
    }
    if (pub) {
        // a public network: what people see next to my posts, as the site's mySettings (template.html, public part):
        // the name (full, first name and initial, none), the work details, the photo, who opens my profile
        //
        Panel {
            PanelTitle(T["s.pv.title"], Icons.Outlined.Visibility)
            Muted3(T["s.pv.subPub"])
            Pick(T["s.pv.name"], "", pv.optString("name").ifEmpty { "initial" }, listOf("full", "initial", "hidden"), { T["s.pv.name.$it"] }) { save("name" to it) }
            val work = pv.optInt("role", 1) == 1 && pv.optInt("company", 1) == 1 && pv.optInt("field", 1) == 1
            Sw(T["s.s2.work"], T["s.s2.workH"], work) { v -> val x = if (v) 1 else 0; save("role" to x, "company" to x, "field" to x) }
            Sw(T["s.pv.anon"], T["s.pv.anonH"], pv.optInt("anon") == 1 || pv.optBoolean("anon")) { v -> save("anon" to if (v) 1 else 0) }
            Sw(T["s.pv.photo"], "", pv.optInt("photo", 1) == 1) { v -> save("photo" to if (v) 1 else 0) }
            val prof = pv.optString("profile").ifEmpty { "all" }.let { if (it == "org") "all" else it }
            Pick(T["s.pv.profile"], T["s.s2.profileH"], prof, listOf("all", "none"), { T["s.pv.profile.$it"] }) { v ->
                val x = if (v != "none") 1 else 0; save("profile" to v, "activity" to x, "follow" to x) }
            Sw(T["s.s2.suggest"], T["s.s2.suggestH"], pv.optInt("experts", 1) == 1) { v -> save("experts" to if (v) 1 else 0) }
            Sw(T["s.r38.find"], T["s.r38.findH"], Find.findable(u)) { v -> save("find" to if (v) 1 else 0) }
        }
        return
    }
    Panel {
        PanelTitle(T["s.pv.orgT"], Icons.Outlined.Visibility)
        Muted3(T["s.pv.orgS", "org" to Repo.orgName(T.lang)])
        Row(Modifier.fillMaxWidth().padding(top = 8.dp).clickable { }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(T["s.s2.suggest"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                Muted3(T["s.pv.orgExpertsH"])
            }
            val on = pv.optInt("experts", 1) == 1
            Switch(on, { v ->
                val nn = JSONObject(((Repo.mineNow("priv") as? JSONObject) ?: JSONObject()).toString()).put("experts", if (v) 1 else 0)
                Repo.showMine("priv", nn)
                scope.launch { val r = st.io { Repo.setMineObj("priv", nn) }.getOrNull(); st.changed(); if (r?.ok != true) st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])]) }
            }, colors = SwitchDefaults.colors(checkedTrackColor = k.primary, checkedThumbColor = k.onPrimary))
        }
        // people can find me in the people search (public_block.js): off on a public network until turned on
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(T["s.r38.find"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                Muted3(T["s.r38.findH"])
            }
            Switch(Find.findable(u), { v ->
                val nn = JSONObject(((Repo.mineNow("priv") as? JSONObject) ?: JSONObject()).toString()).put("find", if (v) 1 else 0)
                Repo.showMine("priv", nn)
                scope.launch { val r = st.io { Repo.setMineObj("priv", nn) }.getOrNull(); st.changed(); if (r?.ok != true) st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])]) }
            }, colors = SwitchDefaults.colors(checkedTrackColor = k.primary, checkedThumbColor = k.onPrimary))
        }
    }
}

/** My data (privacy rights): the notice, a copy of my data as a JSON file, and deleting my account when the organization allows it. */
@Composable
fun MyDataPanel(st: AppState) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val u = Repo.meUser() ?: return
    val org = Repo.D.optJSONObject("org") ?: JSONObject()
    var del by remember { mutableStateOf(false) }
    @Composable fun GdRow(title: String, help: String, button: @Composable () -> Unit) {
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
            Muted3(help); button()
        }
    }
    Panel {
        PanelTitle(T["s.gd.title"], Icons.Outlined.PrivacyTip)
        Muted3(T["s.gd.sub"])
        GdRow(T["s.gd.what"], T["s.gd.whatH"]) { KOutlined({ st.go(Screen.Page("privacy")) }) { Icon(Icons.Outlined.Description, null); Spacer(Modifier.width(6.dp)); Text(T["s.gd.read"]) } }
        HorizontalDivider(color = k.line)
        GdRow(T["s.gd.export"], T["s.gd.exportH"]) { KOutlined({
            val name = u.optString("display")
            val acc = JSONObject(u.toString()).apply { remove("pw"); remove("fails"); remove("lockUntil") }
            fun arr(f: (JSONObject) -> Boolean) = JSONArray().also { a -> Repo.list("extra").filter(f).forEach { a.put(it) } }
            val data = JSONObject().put("exported", java.time.Instant.now().toString()).put("system", "Kohai").put("organization", Repo.orgName(T.lang))
                .put("account", acc).put("roles", JSONArray().also { a -> Repo.list("assign").filter { it.optString("user") == Repo.me }.forEach { a.put(it) } })
                .put("posts", arr { it.optString("by") == name })
                .put("answers", JSONArray().also { out -> Repo.D.optJSONObject("answers")?.let { o -> o.keys().forEach { pid -> o.optJSONArray(pid)?.let { l -> for (i in 0 until l.length()) l.optJSONObject(i)?.takeIf { it.optString("by") == name }?.let { out.put(JSONObject(it.toString()).put("post", pid)) } } } } })
                .put("comments", JSONArray().also { out -> Repo.D.optJSONObject("comments")?.let { o -> o.keys().forEach { pid -> o.optJSONArray(pid)?.let { l -> for (i in 0 until l.length()) l.optJSONArray(i)?.takeIf { it.optString(0) == name }?.let { c -> out.put(JSONObject().put("post", pid).put("text", c.optString(1))) } } } } })
                .put("onboarding", Repo.D.optJSONObject("onboard")?.optJSONObject(Repo.me) ?: JSONObject.NULL).put("mentor", Repo.D.optJSONObject("mentor")?.optString(Repo.me)?.ifEmpty { null } ?: JSONObject.NULL)
                .put("saved", JSONArray().also { a -> Repo.D.optJSONObject("marks")?.let { m -> m.keys().forEach { if (m.optBoolean(it)) a.put(it) } } })
                .put("activity", JSONArray().also { a -> Repo.list("audit").filter { it.optString("actor") == name }.forEach { a.put(it) } })
            val f = java.io.File(java.io.File(ctx.cacheDir, "photos").apply { mkdirs() }, "kohai-" + u.optString("username") + ".json")
            f.writeText(data.toString(2))
            val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), T["s.gd.export"]))
        }) { Icon(Icons.Outlined.Download, null); Spacer(Modifier.width(6.dp)); Text(T["s.gd.exportBtn"]) } }
        HorizontalDivider(color = k.line)
        GdRow(T["s.gd.fix"], T["s.gd.fixH"]) { KOutlined({ st.tab("me") }) { Text(T["s.gd.fixBtn"]) } }
        if (org.optInt("selfDelete", 0) == 1 || org.optBoolean("selfDelete") || Repo.isPublic) {
            HorizontalDivider(color = k.line)
            GdRow(T["s.gd.delete"], T[if (org.optString("delContent") == "anon") "s.gd.deleteH" else "s.gd.deleteH2"]) {
                KOutlined({ del = true }) { Icon(Icons.Outlined.DeleteForever, null, tint = k.warn); Spacer(Modifier.width(6.dp)); Text(T["s.gd.deleteBtn"], color = k.warn) } }
        }
    }
    if (del) {
        var typed by remember { mutableStateOf("") }
        var err by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { del = false }, containerColor = k.solid,
            title = { Text(T["s.gd.delete"], color = k.text) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(T[if (org.optString("delContent") == "anon") "s.gd.deleteH" else "s.gd.deleteH2"], color = k.text)
                OutlinedTextField(typed, { typed = it; err = "" }, colors = fieldColors(), label = { Text(T["s.gd.typeUser", "u" to u.optString("username")]) }, singleLine = true,
                    isError = err.isNotEmpty(), supportingText = { if (err.isNotEmpty()) Text(err) }, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
            } },
            confirmButton = { TextButton({
                if (typed.trim() != u.optString("username")) { err = T["s.gd.typeWrong"]; return@TextButton }
                scope.launch {
                    val r = st.io { Net.post("/api/me/delete", JSONObject().put("username", typed.trim())) }.getOrNull()
                    if (r?.ok == true) { del = false; st.io { if (!Repo.isPublic) Twin.forget(); Net.forgetSession(); Repo.signOut() }; st.reset(Screen.Login); st.snack.showSnackbar(T["s.gd.deleted"]) }
                    else err = r?.err() ?: T["srv.off"]
                }
            }) { Text(T["s.gd.deleteBtn"], color = k.warn) } },
            dismissButton = { TextButton({ del = false }) { Text(T["cancel"]) } })
    }
}

/** Text size, kept in the account like on the site (fs: m or l); the whole app grows with it. */
/* Accessibility in the app:
   the same choices as the site's menu that mean something on a phone, kept in the account (fs, sp, hc, ff) so the
   site and the app match. Each one changes the whole app at once. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyA11yPanel(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val u = Repo.meUser() ?: return
    // the site keeps these as a_fs, a_hc, a_sp, a_ff (and fs as m or l); the app kept fs, hc, sp, ff. Each side read
    // only its own, so a choice made on one, or "back to default" there, did not reach the other.
    // Both are written now, and a11y() reads the site's first.
    fun set(field: String, v: String) {
        Repo.meUser()?.put(field, if (field == "fs") (if (v == "m") "m" else v) else v); Repo.showMine("a_$field", v); st.changed()
        scope.launch { val r = st.io { Repo.setMine("a_$field", v) }.getOrNull(); if (r?.ok != true) st.snack.showSnackbar(r?.err() ?: T["srv.off"]) }
    }
    @Composable fun Row4(title: String, help: String, field: String, opts: List<Pair<String, String>>, def: String) {
        val cur = a11y(u, field).ifEmpty { def }.let { c -> if (opts.any { it.first == c }) c else def }
        Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
        if (help.isNotEmpty()) Text(help, style = MaterialTheme.typography.bodySmall, color = k.muted)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            opts.forEach { (v, label) -> KChip(label, cur == v) { set(field, v) } } }
        Spacer(Modifier.height(12.dp))
    }
    Panel {
        PanelTitle(T["s.ax.title"], Icons.Outlined.Accessibility)
        Row4(T["s.r9.fs"], "", "fs", listOf("m" to T["s.r9.fs.m"], "l" to T["s.r9.fs.l"], "xl" to T["s.r9.fs.xl"], "xxl" to T["s.r9.fs.xxl"]), "m")
        Row4(T["s.r9.hc"], T["s.r9.hcH"], "hc", listOf("n" to T["s.r9.hc.n"], "on" to T["s.r9.hc.on"]), "n")
        Row4(T["s.r9.sp"], T["s.r9.spH"], "sp", listOf("n" to T["s.r9.sp.n"], "w" to T["s.r9.sp.w"]), "n")
        Row4(T["s.r9.ff"], T["s.r9.ffH"], "ff", listOf("n" to T["s.r9.ff.n"], "on" to T["s.r9.ff.on"]), "n")
        Row4(T["s.r9.rm"], T["s.r9.rmH"], "rm", listOf("n" to T["s.r9.rm.n"], "on" to T["s.r9.rm.on"]), "n")
        val any = listOf("fs", "hc", "sp", "ff", "rm").any { a11y(u, it).let { v -> v.isNotEmpty() && v != "m" && v != "n" } }
        if (any) TextButton({ listOf("fs" to "m", "hc" to "n", "sp" to "n", "ff" to "n", "rm" to "n").forEach { (f, v) -> if (a11y(u, f).let { it.isNotEmpty() && it != v }) set(f, v) } }) {
            Text(T["s.r9.a11yReset"]) }
    }
}


/** An accessibility choice of the account: the site's field (a_hc) first, then the app's older one (hc). */
fun a11y(u: org.json.JSONObject?, k: String): String = u?.optString("a_$k").orEmpty().ifEmpty { u?.optString(k).orEmpty() }
