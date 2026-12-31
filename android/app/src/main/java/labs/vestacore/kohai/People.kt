package labs.vestacore.kohai

import androidx.compose.foundation.background
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.MobileOff
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom

/*
 * People and units, as on the site's admin pages: the list of people with a search, adding and editing a person
 * (name, email, phone, units, region, job, roles and where they apply, mentor), disabling sign-in and a temporary password;
 * the units as a tree (add, a sub-unit, rename, move, delete when empty) and the regions.
 */

@Composable
private fun Hint4(text: String, modifier: Modifier = Modifier) =
    // a line tall enough for the Hebrew letters
    // 
    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content, lineHeight = 19.sp), color = LocalLook.current.muted, modifier = modifier)

@Composable
private fun Lbl(text: String) = Text(text, style = MaterialTheme.typography.labelLarge, color = LocalLook.current.text, modifier = Modifier.padding(top = 6.dp))

/** The units as a flat list with their depth, parents first. */
fun flatUnits(): List<Pair<JSONObject, Int>> {
    val all = Repo.units(); val out = mutableListOf<Pair<JSONObject, Int>>()
    fun walk(parent: String?, d: Int) {
        all.filter { u -> val p = u.optString("parent"); if (parent == null) (p.isEmpty() || p == "null" || all.none { it.optString("id") == p }) else p == parent }
            .forEach { u -> out.add(u to d); walk(u.optString("id"), d + 1) }
    }
    walk(null, 0); return out
}

/** A unit with the units above it, as the site's unitPath: "IT department / Field team". */
fun unitPath(id: String): String {
    val all = Repo.units(); val out = ArrayList<String>(); var x: String? = id; var n = 0
    while (!x.isNullOrEmpty() && x != "null" && n++ < 20) { val u = all.firstOrNull { it.optString("id") == x } ?: break; out.add(0, Repo.name(u, T.lang)); x = u.optString("parent") }
    return out.joinToString(" / ")
}

/** A temporary password like the site's: Tmp-1234-ab. */
// the same first password as the site (server_block.js genPw): 4 groups of 4 from 57 letters and digits. It was
// "Tmp-1234-ab", about 4.8 million choices, while the site's has about 10^28
private fun tempPw(): String {
    val r = SecureRandom(); val a = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
    return (0 until 4).joinToString("-") { (0 until 4).map { a[r.nextInt(a.length)] }.joinToString("") }
}

private fun manageIn(unit: String) = Repo.isAdmin() || Repo.canIn("manage_users", unit)

/** Roles I can give at a scope: never more than I have there. */
private fun grantable(scope: String): List<JSONObject> = grantable0(scope).filter { !(Repo.isPublic && it.optString("id") == "unit_admin") }

private fun grantable0(scope: String): List<JSONObject> {
    if (Repo.isAdmin()) return Repo.list("roles")
    val mine = Repo.list("assign").filter { it.optString("user") == Repo.me && (it.optString("scope") == "org" || it.optString("scope") == scope || (scope != "org" && Repo.canIn("manage_users", scope))) }
        .flatMap { a -> Repo.list("roles").firstOrNull { it.optString("id") == a.optString("role") }?.optJSONArray("perms")?.let { p -> (0 until p.length()).map { p.optString(it) } } ?: emptyList() }.toSet()
    return Repo.list("roles").filter { r -> r.optJSONArray("perms")?.let { p -> (0 until p.length()).all { p.optString(it) in mine } } == true && r.optJSONArray("perms")?.let { p -> (0 until p.length()).none { p.optString(it) == "admin" } } == true }
}

@Composable
fun PeoplePage(st: AppState) {
    if (Repo.isPublic) { PubPeoplePage(st); return }   // a public network has a People page of its own
    val k = LocalLook.current
    var q by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("all") }
    val roles = Repo.list("roles")
    val units = Repo.units()
    fun under(id: String, top: String): Boolean { var x: String? = id; var n = 0; while (!x.isNullOrEmpty() && x != "null" && n++ < 20) { if (x == top) return true; x = units.firstOrNull { it.optString("id") == x }?.optString("parent") }; return false }
    // a manager of a unit sees the people of that unit, as the line above the list says and as on the site
    val people = Repo.list("users").filter { !it.optBoolean("del") && Repo.seesUser(it) }
        .filter { q.isBlank() || listOf(it.optString("display"), it.optString("username"), it.optString("email")).any { s -> s.contains(q.trim(), true) } }
        .filter { u -> unit == "all" || unitsOf(u).any { under(it, unit) } }
        .sortedBy { it.optString("display") }
    val owner = Repo.owner()
    val onb = Repo.D.optJSONObject("onboard"); val mentor = Repo.D.optJSONObject("mentor")
    LazyColumn(contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // the site's lead, and its two buttons: a new person, and starting an onboarding (the onboarding screen does it)
        item { Hint4(T["s.lead.people"]) }
        if (!Repo.can("manage_users", orgOnly = true) && !Repo.isAdmin()) item { Hint4(T["s.users.scopeNote"]) }
        item { KButton({ st.go(Screen.Page("person", "new")) }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.PersonAdd, null); Spacer(Modifier.width(6.dp)); Text(T["s.users.add"]) } }
        if (canRunPaths()) item { KOutlined({ st.tab("onb") }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.School, null); Spacer(Modifier.width(6.dp)); Text(T["s.onb.new"]) } }
        item { SearchField(q, { q = it }, T["ppl.search"]) }
        // the site's filter by unit
        if (units.size > 1) item { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KChip(T["s.pp.all"], unit == "all") { unit = "all" }
            units.forEach { x -> KChip(Repo.name(x, T.lang), unit == x.optString("id")) { unit = x.optString("id") } } } }
        item { Hint4(T["ppl.count", "n" to people.size]) }
        items(people, key = { "u:" + it.optString("id") }) { u ->
            val uid = u.optString("id")
            // the same lines as a row of the site's People page: who, onboarding or mentoring, where, what they may do, and the state
            val inOnb = onb?.has(uid) == true
            val prog = if (inOnb) Repo.pathOf(uid).let { all -> all.count { Repo.stateOf(uid, it.optString("id")) == "done" } to all.size } else null
            val men = mentor?.optString(uid)?.takeIf { it.isNotEmpty() }?.let { Repo.user(it) }
            val mentees = mentor?.keys()?.asSequence()?.filter { mentor.optString(it) == uid && onb?.has(it) == true }?.mapNotNull { Repo.user(it)?.optString("display") }?.toList().orEmpty()
            val line = when {
                prog != null && men != null -> T["s.pp.inOnb", "a" to prog.first, "b" to prog.second, "m" to men.optString("display")]
                prog != null -> T["s.pp.inOnbNoM", "a" to prog.first, "b" to prog.second]
                mentees.isNotEmpty() -> T["s.pp.mentorOf", "n" to mentees.joinToString(", ")]
                else -> "" }
            val region = Repo.list("regions").firstOrNull { it.optString("id") == u.optString("region") }?.let { Repo.name(it, T.lang) }.orEmpty()
            val state = if (u.optBoolean("blocked") || u.optInt("blocked") == 1) "s.users.blocked" else if (u.optBoolean("mustChange")) "s.users.pending" else "s.users.active"
            Panel(onClick = { st.go(Screen.Page("person", uid)) }, pad = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Avatar(u.optString("display"), 40.dp); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(u.optString("display"), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (uid == owner) Row(Modifier.clip(RoundedCornerShape(999.dp)).background(k.tonal).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, null, tint = k.onTonal, modifier = Modifier.size(13.dp)); Spacer(Modifier.width(4.dp))
                            Text(T["s.own.badge"], style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = k.onTonal) }
                        Text(u.optString("username"), style = MaterialTheme.typography.bodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, textDirection = TextDirection.Ltr), color = k.muted)
                        if (line.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (prog != null) Icons.Outlined.School else Icons.Outlined.Groups, null, tint = k.primary, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(5.dp))
                            Text(line, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.text) }
                        unitsOf(u).map { unitPath(it) }.filter { it.isNotEmpty() }.forEach { Hint4(it) }
                        if (region.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.LocationOn, null, tint = k.muted, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Hint4(region) }
                        Repo.list("assign").filter { it.optString("user") == uid }.forEach { a ->
                            val rid = a.optString("role")
                            val where = if (a.optString("scope") == "org") T["s.scope.org"] else T["s.scope.unit", "unit" to Repo.unitName(a.optString("scope"), T.lang).ifEmpty { "?" }]
                            Text(androidx.compose.ui.text.buildAnnotatedString { append(roleName(roles.firstOrNull { it.optString("id") == rid }, rid)); append(" ")
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = k.muted)); append(where); pop() },
                                style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.text)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(T[state], style = MaterialTheme.typography.labelSmall, color = if (state == "s.users.active") k.onTonal else k.warn,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(if (state == "s.users.active") k.tonal else k.warnBg).padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
        }
    }
}

/** Adding or editing a person, with the same fields and checks as the site's form. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonPage(st: AppState, id: String) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val isNew = id == "new"
    val u0 = if (isNew) null else Repo.user(id) ?: run { Centered { Text(T["s.gd.gone"]) }; return }
    var username by remember(id) { mutableStateOf(u0?.optString("username") ?: "") }
    var display by remember(id) { mutableStateOf(u0?.optString("display") ?: "") }
    var email by remember(id) { mutableStateOf(u0?.optString("email") ?: "") }
    var phone by remember(id) { mutableStateOf(u0?.optString("phone") ?: "") }
    var region by remember(id) { mutableStateOf(u0?.optString("region") ?: "") }
    var job by remember(id) { mutableStateOf(u0?.optString("job") ?: "") }
    // a public network has no onboarding jobs: the job is the one the person wrote (as the site, public_block.js)
    var jobText by remember(id) { mutableStateOf(u0?.optString("role") ?: "") }
    var mentor by remember(id) { mutableStateOf(if (isNew) "" else Repo.D.optJSONObject("mentor")?.optString(id) ?: "") }
    val units = remember(id) { mutableStateListOf<String>().apply { u0?.optJSONArray("units")?.let { a -> for (i in 0 until a.length()) add(a.optString(i)) } } }
    val assigns = remember(id) { mutableStateListOf<Pair<String, String>>().apply { if (!isNew) Repo.list("assign").filter { it.optString("user") == id }.forEach { add(it.optString("role") to it.optString("scope")) } } }
    var err by remember(id) { mutableStateOf("") }
    var temp by remember { mutableStateOf<List<String>?>(null) }  // name, password, email, username
    var addRole by remember { mutableStateOf(false) }
    var blockAsk by remember { mutableStateOf(false) }
    var offKind by remember { mutableStateOf("block") }  // the site's window: disable, or remove from the network
    val rolesEditable = id != Repo.me || Repo.isAdmin()
    val flat = flatUnits()

    fun save() {
        val un = username.trim().lowercase()
        when {
            isNew && !Regex("^[a-z0-9._-]{3,}$").matches(un) -> { err = T["s.users.badName"]; return }
            isNew && Repo.list("users").any { it.optString("username") == un } -> { err = T["s.users.taken"]; return }
            display.isBlank() -> { err = T["s.users.needDisplay"]; return }
            !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim()) -> { err = T["s.users.needEmail"]; return }
            units.isEmpty() && !Repo.isPublic -> { err = T["s.users.needUnit"]; return }
        }
        val pw = if (isNew) tempPw() else null
        val uid = if (isNew) Repo.newId("p") else id
        scope.launch {
            val r = st.io { Repo.edit(listOf("users", "assign", "mentor")) { p ->
                val us = p.getJSONArray("users")
                if (isNew) us.put(JSONObject().put("id", uid).put("username", un).put("display", display.trim()).put("email", email.trim()).put("phone", phone.trim())
                    .put("units", JSONArray(units.toList())).put("region", region).put("pw", pw).put("mustChange", true).put("blocked", false).put("lang", "en")
                    .put("theme", Repo.D.optJSONObject("org")?.optString("theme") ?: "material").put("mode", "device").put("fails", 0).put("lockUntil", 0).also { if (Repo.isPublic) { if (jobText.isNotBlank()) it.put("role", jobText.trim()) } else if (job.isNotEmpty()) it.put("job", job) })
                else for (i in 0 until us.length()) us.optJSONObject(i)?.takeIf { it.optString("id") == uid }?.let {
                    it.put("display", display.trim()).put("email", email.trim()).put("phone", phone.trim()).put("units", JSONArray(units.toList())).put("region", region)
                    if (Repo.isPublic) { it.put("role", jobText.trim()); it.remove("job") }
                    else if (job.isNotEmpty()) it.put("job", job) else it.remove("job")
                }
                if (rolesEditable) {
                    val all = p.getJSONArray("assign"); val keep = JSONArray()
                    for (i in 0 until all.length()) all.optJSONObject(i)?.takeIf { it.optString("user") != uid }?.let { keep.put(it) }
                    val list = if (assigns.none { it.first == "member" && it.second == "org" }) listOf("member" to "org") + assigns else assigns.toList()
                    list.forEach { (role, sc) -> keep.put(JSONObject().put("user", uid).put("role", role).put("scope", sc)) }
                    p.put("assign", keep)
                } else p.remove("assign")
                val m = p.getJSONObject("mentor"); if (mentor.isNotEmpty() && mentor != uid) m.put(uid, mentor) else m.remove(uid)
            } }.getOrNull()
            st.changed()
            if (r?.ok == true) { if (pw != null) temp = listOf(display.trim(), pw, email.trim(), un) else { st.snack.showSnackbar(T["s.common.saved"]); st.back() } }
            else err = deniedWords(r)
        }
    }

    // A person opens on all their activity; their details are the second tab
    val acts = u0 != null && Repo.seesActivity(u0); val edits = u0 == null || Repo.editsUser(u0)
    var tab by remember(id) { mutableStateOf(if (acts) "act" else "edit") }
    val tabs: @Composable () -> Unit = {
        if (acts && edits) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KChip(T["s.act.t"], tab == "act") { tab = "act" }; KChip(T["s.users.acct"], tab == "edit") { tab = "edit" } }
    }
    // the same header and the tabs under it on both tabs, so nothing jumps when switching
    val head: @Composable (JSONObject) -> Unit = { u ->
        Panel(pad = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(u.optString("display"), 52.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(u.optString("display"), style = MaterialTheme.typography.titleLarge.copy(textDirection = Auto), color = k.text)
                    // a public network: what the person does and where, not their login (as the site)
                    Hint4(listOf(Jobs.name(u.optString("job")).takeIf { u.optString("job").isNotEmpty() }.orEmpty(),
                        if (Repo.isPublic) listOf(u.optString("role"), u.optString("company")).filter { it.isNotEmpty() }.joinToString(" · ") else u.optString("username"),
                        if (u.optBoolean("mustChange")) T["s.users.pending"] else "").filter { it.isNotEmpty() }.joinToString(" · "))
                }
            }
            if (u.optBoolean("blocked")) Text(T["s.users.blockedNote", "n" to u.optString("display")], color = k.warn, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
        }
    }
    if (u0 != null && tab == "act") {
        Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            head(u0)
            tabs()
            PersonActivity(st, id)
            Spacer(Modifier.height(8.dp))
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (u0 != null) { head(u0); tabs() }
        Panel {
            PanelTitle(T["s.users.acct"], Icons.Outlined.Settings)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(username, { username = it.take(40); err = "" }, enabled = isNew, colors = fieldColors(), label = { Text(T["s.users.username"]) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                OutlinedTextField(display, { display = it.take(80); err = "" }, colors = fieldColors(), label = { Text(T["s.users.display"]) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                OutlinedTextField(email, { email = it.take(120); err = "" }, colors = fieldColors(), label = { Text(T["s.users.email"]) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                OutlinedTextField(phone, { phone = it.take(30) }, colors = fieldColors(), label = { Text(T["s.users.phone"]) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
            }
        }
        // a public network has no units, home regions or mentors
        if (!Repo.isPublic) Panel {
            PanelTitle(T["s.users.units"], Icons.Outlined.AccountTree)
            flat.forEach { (unit, d) ->
                val uid = unit.optString("id"); val ok = manageIn(uid)
                Row(Modifier.fillMaxWidth().clickable(enabled = ok) { if (uid in units) units.remove(uid) else units.add(uid); err = "" }.padding(start = (d * 18).dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(uid in units, { if (it) units.add(uid) else units.remove(uid); err = "" }, enabled = ok, colors = CheckboxDefaults.colors(checkedColor = k.primary))
                    Text(Repo.name(unit, T.lang), style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = if (ok) k.text else k.muted)
                }
            }
            Lbl(T["s.users.region"])
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                KChip(T["s.users.noRegion"], region.isEmpty()) { region = "" }
                Repo.list("regions").forEach { r -> KChip(Repo.name(r, T.lang), region == r.optString("id"), icon = Icons.Outlined.LocationOn) { region = r.optString("id") } }
            }
            if (Repo.isPublic) {
                OutlinedTextField(jobText, { jobText = it.take(80) }, colors = fieldColors(), label = { Text(T["s.pv.role"]) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
            } else {
                Lbl(T["s.r10.job"])
                Hint4(T["s.r10.jobH"])
                JobField(if (job.isEmpty()) "" else Jobs.name(job), T["s.r10.job"], Modifier.fillMaxWidth().padding(top = 4.dp), free = false, none = T["s.r10.jobNone"]) { _, id -> job = id }
            }
        }
        Panel {
            PanelTitle(T["s.users.roles"], Icons.Outlined.Groups)
            if (assigns.isEmpty()) Hint4(T["s.users.noRoles"])
            assigns.toList().forEachIndexed { i, (role, sc) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Repo.name(Repo.list("roles").firstOrNull { it.optString("id") == role }, T.lang), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                        Hint4((if (T.lang == "he") "\u200F" else "\u200E") + (if (sc == "org") T["s.scope.org"] else T["s.scope.unit", "unit" to "\u2068" + Repo.unitName(sc, T.lang) + "\u2069"]))
                    }
                    if (rolesEditable && grantable(sc).any { it.optString("id") == role }) IconButton({ assigns.removeAt(i) }) { Icon(Icons.Outlined.Close, T["s.users.rmRole"], tint = k.muted) }
                }
            }
            if (rolesEditable) TextButton({ addRole = true }) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.r22.addPerm"]) }
            else Hint4(T["s.users.ownRoles"])
        }
        if (!Repo.isPublic) Panel {
            PanelTitle(T["s.users.mentor"], Icons.Outlined.School)
            Hint4(T["s.users.mentorH"])
            Choice(T["s.users.noMentor"], "", mentor.isEmpty()) { mentor = "" }
            Repo.list("users").filter { !it.optBoolean("del") && !it.optBoolean("blocked") && it.optString("id") != id && (it.optJSONArray("units")?.length() ?: 0) > 0 }
                .sortedBy { it.optString("display") }.forEach { p -> Choice(p.optString("display"), p.optString("role"), mentor == p.optString("id")) { mentor = p.optString("id") } }
        }
        if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodyMedium)
        KButton({ save() }, Modifier.fillMaxWidth()) { Icon(if (isNew) Icons.Outlined.PersonAdd else Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T[if (isNew) "s.users.add" else "s.common.save"]) }
        if (u0 != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (id != Repo.me) KOutlined({
                if (!u0.optBoolean("blocked")) { offKind = "block"; blockAsk = true; return@KOutlined }
                scope.launch {
                    val r = st.io { Repo.edit(listOf("users")) { p -> val us = p.getJSONArray("users"); for (i in 0 until us.length()) us.optJSONObject(i)?.takeIf { it.optString("id") == id }?.put("blocked", false) } }.getOrNull()
                    st.changed(); if (r?.ok != true) err = deniedWords(r)
                }
            }, Modifier.weight(1f)) { Icon(Icons.Outlined.Block, null); Spacer(Modifier.width(4.dp)); Text(T[if (u0.optBoolean("blocked")) "s.users.unblock" else "s.users.block"], maxLines = 1) }
            KOutlined({
                val pw = tempPw()
                scope.launch {
                    val r = st.io { Repo.edit(listOf("users")) { p -> val us = p.getJSONArray("users"); for (i in 0 until us.length()) us.optJSONObject(i)?.takeIf { it.optString("id") == id }
                        ?.put("pw", pw)?.put("mustChange", true)?.put("fails", 0)?.put("lockUntil", 0) } }.getOrNull()
                    st.changed(); if (r?.ok == true) temp = listOf(u0.optString("display"), pw, u0.optString("email"), u0.optString("username")) else err = deniedWords(r)
                }
            }, Modifier.weight(1f)) { Icon(Icons.Outlined.LockReset, null); Spacer(Modifier.width(4.dp)); Text(T["s.users.reset"], maxLines = 1) }
        }
        // signing the person out of every device: the site and the app
        if (u0 != null) {
            var soAsk by remember(id) { mutableStateOf(false) }
            KOutlined({ soAsk = true }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.MobileOff, null); Spacer(Modifier.width(4.dp)); Text(T["s.so.btn"], maxLines = 1) }
            if (soAsk) androidx.compose.material3.AlertDialog(onDismissRequest = { soAsk = false }, containerColor = k.solid,
                title = { Text(T["s.so.q", "n" to u0.optString("display")]) }, text = { Text(T["s.so.p"]) },
                confirmButton = { TextButton({
                    soAsk = false
                    scope.launch {
                        val r = st.io { Net.post("/api/admin/users/$id/signout") }.getOrNull()
                        if (r?.ok == true) {
                            if (id == Repo.me) { st.io { if (!Repo.isPublic) Twin.forget(); Net.leaveSession(); Repo.signOut() }; st.reset(Screen.Login) }
                            else st.snack.showSnackbar(T["s.so.done", "n" to u0.optString("display")])
                        } else err = r?.err()?.let { e -> T["s.$e"].takeIf { !it.startsWith("s.") } } ?: T["srv.off"]
                    }
                }) { Text(T["s.so.btn"]) } },
                dismissButton = { TextButton({ soAsk = false }) { Text(T["cancel"]) } })
        }
        // removing the person, as the site's "Remove from the network" / "Leaving"
        // 
        if (u0 != null && id != Repo.me) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KOutlined({ offKind = "block"; blockAsk = true }, Modifier.weight(1f)) {
                Icon(Icons.Outlined.PersonOff, null); Spacer(Modifier.width(4.dp)); Text(T["s.off.btn"], maxLines = 1) }
            // deleting the account straight, as the site's button beside it
            KOutlined({ offKind = "delete"; blockAsk = true }, Modifier.weight(1f)) {
                Icon(Icons.Outlined.DeleteForever, null, tint = k.warn); Spacer(Modifier.width(4.dp)); Text(T["s.r38.delAcc"], maxLines = 1, color = k.warn) }
        }
        if (u0 != null && !u0.optBoolean("blocked")) Hint4(T["s.users.blockH", "n" to u0.optString("display")])
        Spacer(Modifier.height(8.dp))
    }

    // disabling an account can send its owner an email, from a template he can change, or none (public_block.js)
    if (blockAsk && u0 != null) {
        var kind by remember { mutableStateOf("none") }
        var text by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        AlertDialog(onDismissRequest = { if (!busy) blockAsk = false }, containerColor = k.solid,
            title = { Text(T["s.off.title", "n" to u0.optString("display")]) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(T["s.off.lead"], style = MaterialTheme.typography.bodyMedium, color = k.muted)
                val nPosts = Repo.posts().count { it.optString("byId") == id || it.optString("by") == u0.optString("display") }
                listOf("block" to "s.off.block", "delete" to "s.off.delete").forEach { (key, l) ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { offKind = key }.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                        androidx.compose.material3.RadioButton(offKind == key, { offKind = key })
                        Column(Modifier.weight(1f).padding(top = 10.dp)) {
                            Text(T["$l.t"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = if (key == "delete") k.warn else k.text)
                            Text(T[l, "org" to Repo.orgName(T.lang), "a" to nPosts, "b" to 0], style = MaterialTheme.typography.bodySmall, color = k.muted)
                        }
                    }
                }
                Text(T["s.off.posts", "a" to nPosts], style = MaterialTheme.typography.bodySmall, color = k.muted)
                Text(T["s.r38.rmMail"], style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("none" to "s.r38.rmNone", "Terms" to "s.r38.rmTerms", "Content" to "s.r38.rmContent", "Idle" to "s.r38.rmIdle").forEach { (key, l) ->
                        KChip(T[l], kind == key) { kind = key; if (key != "none") text = T["s.r38.rm${key}X"] } }
                }
                if (kind != "none") {
                    OutlinedTextField(text, { text = it.take(2000) }, label = { Text(T["s.r38.rmText"]) }, minLines = 4, modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                    Hint4(T["s.r38.rmTextH"])
                }
            } },
            confirmButton = { TextButton({
                busy = true
                scope.launch {
                    if (kind != "none") {
                        val m = st.io { Net.post("/api/admin/removal-mail", JSONObject().put("id", id).put("text", text.trim()).put("kind", if (offKind == "block") "blocked" else "removed")) }.getOrNull()
                        if (m?.ok != true) { busy = false; err = T["s.r38.rmFail"]; blockAsk = false; return@launch }
                    }
                    val r = if (offKind == "block") st.io { Repo.edit(listOf("users")) { p -> val us = p.getJSONArray("users"); for (i in 0 until us.length()) us.optJSONObject(i)?.takeIf { it.optString("id") == id }?.put("blocked", true) } }.getOrNull()
                    else st.io { Repo.edit(listOf("users", "assign", "mentor", "onboard")) { p ->
                        // as the site: the person, their permissions, and who they mentored or were mentored by
                        val us = p.getJSONArray("users"); val keepU = org.json.JSONArray(); for (i in 0 until us.length()) us.optJSONObject(i)?.takeIf { it.optString("id") != id }?.let { keepU.put(it) }; p.put("users", keepU)
                        val asg = p.getJSONArray("assign"); val keepA = org.json.JSONArray(); for (i in 0 until asg.length()) asg.optJSONObject(i)?.takeIf { it.optString("user") != id }?.let { keepA.put(it) }; p.put("assign", keepA)
                        p.optJSONObject("mentor")?.let { mm -> mm.remove(id); mm.keys().asSequence().toList().forEach { kk -> if (mm.optString(kk) == id) mm.remove(kk) } }
                        p.optJSONObject("onboard")?.remove(id)
                    } }.getOrNull()
                    busy = false; blockAsk = false; st.changed()
                    if (r?.ok != true) err = deniedWords(r) else if (offKind == "delete") { st.snack.showSnackbar(T["s.off.done.delete", "n" to u0.optString("display")]); st.back() }
                }
            }, enabled = !busy) { Text(T["s.off.go"], color = if (offKind == "delete") k.warn else Color.Unspecified) } },
            dismissButton = { TextButton({ blockAsk = false }, enabled = !busy) { Text(T["cancel"]) } })
    }

    temp?.let { (who, pw, mail, un) ->
        // a tap on the password copies it
        val ctx = androidx.compose.ui.platform.LocalContext.current
        AlertDialog(onDismissRequest = { temp = null; if (isNew) st.back() }, containerColor = k.solid,
            title = { Text(T["s.users.tempTitle"], color = k.text) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(T["s.users.temp", "user" to who], color = k.text)
                Text(pw, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr), color = k.primary,
                    modifier = Modifier.fillMaxWidth().clickable {
                        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("Kohai", pw))
                        scope.launch { st.snack.showSnackbar(T["s.r22.pw.copied"]) }
                    }.padding(vertical = 6.dp), textAlign = TextAlign.Center)
                Hint4(T["s.r22.pw.tap"])
                Hint4(T["s.users.tempNote"])
                // the server emails the details itself
                if (mail.isNotEmpty()) { val o = Repo.D.optJSONObject("org")
                    Hint4(if (o?.optString("smtpHost").orEmpty().isNotBlank() || o?.optString("smtpSec") == "graph") T["s.r22.pw.sent", "x" to mail] else T["s.r22.pw.noMail"]) }
                // the sign-in QR, when the organization turned it on
                if (Repo.D.optJSONObject("org")?.optInt("loginQr") == 1) {
                    val host = android.net.Uri.parse(Net.base).host ?: ""
                    val fp = Prefs(KohaiApp.ctx).pin(authority(android.net.Uri.parse(Net.base)))
                    val link = "kohai://setup?s=" + android.net.Uri.encode(Net.base) + (fp?.let { "&fp=" + android.net.Uri.encode(it) } ?: "") +
                        "&u=" + android.net.Uri.encode(un) + "&p=" + android.net.Uri.encode(pw)
                    val bmp = remember(link) { qrBitmap(link) }
                    if (bmp != null) {
                        HorizontalDivider(color = k.line)
                        Text(T["s.lq.t"], style = MaterialTheme.typography.titleSmall, color = k.text)
                        androidx.compose.foundation.Image(bmp.asImageBitmap(), null, Modifier.size(180.dp).align(Alignment.CenterHorizontally))
                        Hint4(T["s.lq.h"])
                    }
                }
            } },
            confirmButton = { TextButton({ temp = null; if (isNew) st.back() }) { Text(T["s.common.close"]) } })
    }
    if (addRole) {
        val scopes = buildList { if (Repo.isAdmin()) add("org"); flat.forEach { (u, _) -> if (manageIn(u.optString("id"))) add(u.optString("id")) } }
        var sc by remember { mutableStateOf(scopes.firstOrNull() ?: "org") }
        var role by remember { mutableStateOf("") }
        var e2 by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { addRole = false }, containerColor = k.solid,
            title = { Text(T["s.users.roles"], color = k.text) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(T["s.r22.permWhere"], style = MaterialTheme.typography.titleSmall, color = k.muted)
                scopes.forEach { s -> Choice(if (s == "org") T["s.scope.org"] else T["s.scope.unit", "unit" to "\u2068" + Repo.unitName(s, T.lang) + "\u2069"], "", sc == s) { sc = s; role = "" } }
                HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 6.dp))
                Text(T["s.r22.permWhich"], style = MaterialTheme.typography.titleSmall, color = k.muted)
                Hint4(T["s.r22.memberAll"])
                grantable(sc).filter { it.optString("id") != "member" }.forEach { r -> Choice(Repo.name(r, T.lang), "", role == r.optString("id")) { role = r.optString("id"); e2 = "" } }
                if (e2.isNotEmpty()) Text(e2, color = k.warn, style = MaterialTheme.typography.bodySmall)
            } },
            confirmButton = { KButton({
                when { role.isEmpty() -> {}; assigns.any { it.first == role && it.second == sc } -> e2 = T["s.users.dupRole"]; else -> { assigns.add(role to sc); addRole = false } }
            }, enabled = role.isNotEmpty()) { Text(T["s.r22.addPermOk"]) } },
            dismissButton = { TextButton({ addRole = false }) { Text(T["cancel"]) } })
    }
}

/** What the server refused, in words: the site's own key when there is one. */
fun deniedWords(r: Res?): String {
    if (r == null) return T["srv.off"]
    val e = r.json?.optJSONArray("errors")?.optString(0) ?: r.json?.optJSONObject("error")?.optString("key") ?: r.json?.optString("error") ?: r.err()
    val key = when {
        e.contains("lastAdmin") -> "s.users.lastAdmin"; e.startsWith("users:self") -> "s.users.ownRoles"; e.contains("taken") -> "s.users.taken"
        e.contains("scope") -> "s.users.outScope"; else -> ""
    }
    return if (key.isNotEmpty()) T[key] else T.words(e)
}

/** The units as a tree, and the regions: add, rename, move and delete (when nothing is in them). */
@Composable
fun UnitsPage(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var edit by remember { mutableStateOf<Triple<String, String, String?>?>(null) }  // kind (unit/region), id ("" for new), parent
    val users = Repo.list("users").filter { !it.optBoolean("del") }
    fun count(n: Int) = when (n) { 0 -> T["s.units.users0"]; 1 -> T["s.units.users1"]; else -> T["s.units.users", "n" to n] }
    var shown by remember { mutableStateOf(setOf<String>()) }
    val assign = Repo.list("assign"); val onb = Repo.D.optJSONObject("onboard")
    val posts = Repo.posts().filter { !it.optBoolean("public") && !Repo.trashed(it.optString("id")) }
    val all = Repo.units()
    fun subtree(id: String): Set<String> { val out = mutableSetOf(id); var grew = true
        while (grew) { grew = false; all.forEach { u -> if (u.optString("parent") in out && out.add(u.optString("id"))) grew = true } }; return out }
    Column(Modifier.fillMaxSize().verticalScroll(rememberPageScroll()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Hint4(T["s.lead.structure"])
        Panel {
            PanelTitle(T["s.side.structure"], Icons.Outlined.AccountTree)
            Hint4(T["s.units.what"])
            // each unit with the site's facts: people, managers, editors, posts (with the units under it), people in onboarding
            flatUnits().forEachIndexed { i, (u, d) ->
                val id = u.optString("id")
                val ppl = users.filter { x -> unitsOf(x).contains(id) }
                fun names(role: String) = assign.filter { it.optString("role") == role && it.optString("scope") == id }.mapNotNull { a -> Repo.user(a.optString("user"))?.optString("display") }
                val mg = names("unit_admin"); val ed = names("editor")
                val sub = subtree(id); val np = posts.count { it.optString("unit") in sub }
                val no = ppl.count { onb?.has(it.optString("id")) == true }
                @Composable fun Fact(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, dim: Boolean = false) = Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = k.muted, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp))
                    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = if (dim) k.muted else k.text) }
                if (i > 0) HorizontalDivider(color = k.line, modifier = Modifier.padding(start = (d * 18).dp, top = 8.dp))
                Row(Modifier.fillMaxWidth().padding(start = (d * 18).dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(3.dp).height(34.dp).background(if (d == 0) k.primary else k.line)); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(k.rs)).clickable { shown = if (id in shown) shown - id else shown + id }
                        .semantics { contentDescription = T["s.u.show"] }) {
                        Text(Repo.name(u, T.lang), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text)
                        if (d == 0) Hint4(T["s.u.top"])
                    }
                    if (manageIn(id)) {
                        IconButton({ edit = Triple("unit", "", id) }) { Icon(Icons.Outlined.Add, T["s.units.sub"], tint = k.muted) }
                        IconButton({ edit = Triple("unit", id, u.optString("parent")) }) { Icon(Icons.Outlined.Edit, T["s.common.edit"], tint = k.muted) }
                    }
                }
                FlowRow(Modifier.padding(start = (d * 18 + 13).dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Fact(Icons.Outlined.Groups, count(ppl.size), true)
                    if (mg.isEmpty()) Fact(Icons.Outlined.Settings, T["s.u.none"], true) else Fact(Icons.Outlined.Settings, T["s.u.managers"] + " " + mg.joinToString(", "))
                    if (ed.isNotEmpty()) Fact(Icons.Outlined.Edit, T["s.u.editors"] + " " + ed.joinToString(", "))
                    Fact(Icons.AutoMirrored.Outlined.Article, when (np) { 0 -> T["s.u.posts0"]; 1 -> if (T.lang == "he") "פרסום אחד" else "1 post"; else -> T["s.u.posts", "n" to np] }, true)
                    if (no > 0) Fact(Icons.Outlined.School, T["s.u.onb", "n" to no], true)
                }
                if (id in shown && ppl.isNotEmpty()) FlowRow(Modifier.padding(start = (d * 18 + 13).dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ppl.forEach { x -> Row(verticalAlignment = Alignment.CenterVertically) { Avatar(x.optString("display"), 22.dp); Spacer(Modifier.width(5.dp))
                        Text(x.optString("display"), style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.text) } }
                }
            }
            if (Repo.isAdmin()) TextButton({ edit = Triple("unit", "", null) }, Modifier.padding(top = 6.dp)) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.units.add"]) }
        }
        Panel {
            PanelTitle(T["s.regions.title"], Icons.Outlined.Map)
            Hint4(T["s.regions.what"])
            Repo.list("regions").forEach { r ->
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocationOn, null, tint = k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(Repo.name(r, T.lang), style = MaterialTheme.typography.titleSmall.copy(textDirection = Auto), color = k.text)
                        Hint4(count(users.count { it.optString("region") == r.optString("id") }))
                    }
                    if (Repo.isAdmin()) IconButton({ edit = Triple("region", r.optString("id"), null) }) { Icon(Icons.Outlined.Edit, T["s.common.edit"], tint = k.muted) }
                }
            }
            if (Repo.isAdmin()) TextButton({ edit = Triple("region", "", null) }, Modifier.padding(top = 6.dp)) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(4.dp)); Text(T["s.regions.add"]) }
        }
        Spacer(Modifier.height(8.dp))
    }
    edit?.let { (kind, id, parent0) ->
        val key = if (kind == "unit") "units" else "regions"
        val cur = Repo.list(key).firstOrNull { it.optString("id") == id }
        var he by remember(edit) { mutableStateOf(cur?.optJSONObject("name")?.optString("he") ?: "") }
        var en by remember(edit) { mutableStateOf(cur?.optJSONObject("name")?.optString("en") ?: "") }
        var parent by remember(edit) { mutableStateOf(parent0?.takeIf { it.isNotEmpty() && it != "null" } ?: "") }
        var err by remember(edit) { mutableStateOf("") }
        // a unit cannot move under itself or under one of its own sub-units
        val ban = if (kind == "unit" && id.isNotEmpty()) { val out = mutableSetOf(id); var grew = true
            while (grew) { grew = false; Repo.units().forEach { u -> if (u.optString("parent") in out && out.add(u.optString("id"))) grew = true } }; out } else emptySet()
        fun send(change: (JSONArray) -> JSONArray) = scope.launch {
            val r = st.io { Repo.edit(listOf(key)) { p -> p.put(key, change(p.getJSONArray(key))) } }.getOrNull()
            st.changed(); if (r?.ok == true) edit = null else err = deniedWords(r)
        }
        AlertDialog(onDismissRequest = { edit = null }, containerColor = k.solid,
            title = { Text(cur?.let { Repo.name(it, T.lang) } ?: T[if (kind == "unit") (if (parent0 != null) "s.units.sub" else "s.units.add") else "s.regions.add"], color = k.text) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(en, { en = it.take(80); err = "" }, colors = fieldColors(), label = { Text(T["s.common.nameEn"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                OutlinedTextField(he, { he = it.take(80); err = "" }, colors = fieldColors(), label = { Text(T["s.common.nameHe"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl))
                if (kind == "unit") {
                    Lbl(T["s.units.parent"])
                    Choice(T["s.units.top"], "", parent.isEmpty()) { parent = "" }
                    flatUnits().filter { it.first.optString("id") !in ban }.forEach { (u, d) -> Choice("  ".repeat(d) + Repo.name(u, T.lang), "", parent == u.optString("id")) { parent = u.optString("id") } }
                }
                if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
                if (cur != null) TextButton({
                    if (kind == "unit" && (Repo.units().any { it.optString("parent") == id } || users.any { x -> x.optJSONArray("units")?.let { a -> (0 until a.length()).any { a.optString(it) == id } } == true }
                            || Repo.list("assign").any { it.optString("scope") == id })) { err = T["s.units.cantDel"]; return@TextButton }
                    if (kind == "region") users.count { it.optString("region") == id }.takeIf { it > 0 }?.let { n -> err = T["s.regions.inUse", "n" to n]; return@TextButton }
                    send { a -> JSONArray().also { out -> for (i in 0 until a.length()) a.optJSONObject(i)?.takeIf { it.optString("id") != id }?.let { out.put(it) } } }
                }) { Text(T["s.common.delete"], color = k.warn) }
            } },
            confirmButton = { KButton({
                if (he.isBlank() && en.isBlank()) { err = T["s.common.required"]; return@KButton }
                val name = JSONObject().put("en", en.trim().ifEmpty { he.trim() }).put("he", he.trim().ifEmpty { en.trim() })
                send { a ->
                    if (cur != null) { for (i in 0 until a.length()) a.optJSONObject(i)?.takeIf { it.optString("id") == id }?.let { it.put("name", name); if (kind == "unit") it.put("parent", parent.ifEmpty { null } ?: JSONObject.NULL) } }
                    else a.put(JSONObject().put("id", Repo.newId(if (kind == "unit") "u" else "r")).put("name", name).also { if (kind == "unit") it.put("parent", parent.ifEmpty { null } ?: JSONObject.NULL) })
                    a
                }
            }) { Text(T["s.common.save"]) } },
            dismissButton = { TextButton({ edit = null }) { Text(T["cancel"]) } })
    }
}

