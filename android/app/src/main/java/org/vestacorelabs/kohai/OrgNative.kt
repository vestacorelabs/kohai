package org.vestacorelabs.kohai

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.systemBarsPadding
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/*
 * * the parts of the organization settings people
 * use most are screens of the app itself, not the site's page in a window. They save to the same server keys the site
 * saves (org.logo, cats with pcat, org.a11y), so the site and the app always show the same thing.
 */


@Composable
private fun Line(text: String, color: Color? = null) {
    val k = LocalLook.current
    Text(text, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = color ?: k.muted)
}

/** A message from the server in words (never a code). */
fun saveReason(r: Res?): String {
    val code = r?.json?.optJSONArray("errors")?.optString(0) ?: r?.err()
    return when {
        code == null -> T["srv.off"]
        code == "org:mfaNoMail" -> T["s.srv.mfaNoMail"]
        code == "org:pwMin" -> T["s.srv.pwMin8"]
        code.startsWith("org:") -> T["s.srv.orgBad"]
        else -> T.words(code)
    }
}

private fun decodeLogo(s: String): androidx.compose.ui.graphics.ImageBitmap? = try {
    val i = s.indexOf(",")
    if (!s.startsWith("data:image") || i < 0) null
    else Base64.decode(s.substring(i + 1), Base64.DEFAULT).let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
} catch (e: Exception) { null }

/** The picked picture cut to its own edges and fitted into 384x192, keeping its shape, as the site does (pickOrgLogo). */
private fun logoOf(uri: Uri): String? = try {
    val src = trimLogo(KohaiApp.ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: throw Exception())
    val s = minOf(1f, 384f / src.width, 192f / src.height)
    val out = Bitmap.createScaledBitmap(src, (src.width * s).toInt().coerceAtLeast(1), (src.height * s).toInt().coerceAtLeast(1), true)
    val bo = java.io.ByteArrayOutputStream(); out.compress(Bitmap.CompressFormat.PNG, 100, bo)
    "data:image/png;base64," + Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP)
} catch (e: Exception) { null }

/** The organization's logo: shown at the top of the app and the site, and in emails. */
@Composable
fun OrgLogoRow(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val logo = Repo.D.optJSONObject("org")?.optString("logo").orEmpty()
    val img = orgLogoBitmap()
    fun put(v: String?) {
        val o = Repo.changeKey("org") { o -> if (v == null) o.remove("logo") else o.put("logo", v) }
        scope.launch {
            val r = st.io { Repo.saveKey("org", o) }.getOrNull()
            st.changed(); st.snack.showSnackbar(if (r?.ok == true) T[if (v == null) "set.saved" else "s.org.logoSaved"].let { if (it.startsWith("s.")) T["set.saved"] else it } else saveReason(r))
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) { val v = logoOf(u); if (v == null) scope.launch { st.snack.showSnackbar(T["s.img.bad"]) } else put(v) } }
    Text(T["s.org.logo"], style = MaterialTheme.typography.titleSmall, color = k.text)
    Line(T["s.org.logoH"])
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (img != null) Image(img, null, Modifier.height(56.dp).widthIn(max = 140.dp).background(Color.White, RoundedCornerShape(10.dp)).border(1.dp, k.line, RoundedCornerShape(10.dp)).padding(4.dp), contentScale = ContentScale.Fit)
        KOutlined({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f)) {
            Icon(Icons.Outlined.AddPhotoAlternate, null); Spacer(Modifier.width(6.dp)); Text(T[if (img != null) "s.org.logoChange" else "s.org.logoUp"]) }
        if (img != null) TextButton({ put(null) }) { Icon(Icons.Outlined.Delete, null); Spacer(Modifier.width(4.dp)); Text(T["s.org.logoDel"]) }
    }
}

/** The icons a category can have: the ones the app draws (catIcon), named as the site names them. */
private val CAT_ICONS = listOf("category", "print", "router", "wifi", "lan", "dns", "cloud", "security", "key", "desktop_windows", "laptop",
    "phone_android", "call", "terminal", "android", "window", "mail", "videocam", "cable", "bolt", "credit_card", "description", "construction", "school")

/** The icon that fits a category's name, as on the site. */
private val CAT_GUESS = listOf(
    Regex("linux|לינוקס|ubuntu|debian|centos|red ?hat|alma|rocky|bash|shell|terminal|טרמינל", RegexOption.IGNORE_CASE) to "terminal",
    Regex("android|אנדרואיד", RegexOption.IGNORE_CASE) to "android",
    Regex("windows|ווינדוס|וינדוס|חלונות|microsoft|מיקרוסופט|office|אופיס", RegexOption.IGNORE_CASE) to "window",
    Regex("print|מדפס|scan|סורק", RegexOption.IGNORE_CASE) to "print",
    Regex("router|נתב|switch|מתג|firewall|חומת", RegexOption.IGNORE_CASE) to "router",
    Regex("wi-?fi|wireless|אלחוט|ווייפיי|וויפיי", RegexOption.IGNORE_CASE) to "wifi",
    Regex("network|רשת|lan|vlan|ethernet", RegexOption.IGNORE_CASE) to "lan",
    Regex("server|שרת|dns|dhcp|active directory", RegexOption.IGNORE_CASE) to "dns",
    Regex("cloud|ענן|azure|aws|365", RegexOption.IGNORE_CASE) to "cloud",
    Regex("secur|אבטח|antivirus|אנטי|vpn", RegexOption.IGNORE_CASE) to "security",
    Regex("password|סיסמ|login|כניסה|הרשא|permission|access", RegexOption.IGNORE_CASE) to "key",
    Regex("laptop|נייד", RegexOption.IGNORE_CASE) to "laptop",
    Regex("computer|pc|desktop|מחשב|עמדה|עמדות", RegexOption.IGNORE_CASE) to "desktop_windows",
    Regex("mobile|smartphone|טלפון חכם|סלולר|iphone|אייפון", RegexOption.IGNORE_CASE) to "phone_android",
    Regex("phone|טלפון|טלפוני|call|שיחה", RegexOption.IGNORE_CASE) to "call",
    Regex("mail|מייל|דואר|outlook|exchange", RegexOption.IGNORE_CASE) to "mail",
    Regex("camera|מצלמ|cctv|video|וידאו", RegexOption.IGNORE_CASE) to "videocam",
    Regex("cabl|כבל|כביל|fiber|סיב", RegexOption.IGNORE_CASE) to "cable",
    Regex("power|electric|חשמל|ups|battery|סוללה", RegexOption.IGNORE_CASE) to "bolt",
    Regex("card|כרטיס|pos|קופה|payment|תשלום", RegexOption.IGNORE_CASE) to "credit_card",
    Regex("procedure|נוהל|נהלים|policy|form|טופס|document|מסמך", RegexOption.IGNORE_CASE) to "description",
    Regex("install|התקנ|repair|תיקון|maintenance|תחזוק|tools|כלים", RegexOption.IGNORE_CASE) to "construction",
    Regex("training|הדרכ|course|קורס|learn|לימוד", RegexOption.IGNORE_CASE) to "school")

private fun catGuess(s: String): String? = CAT_GUESS.firstOrNull { it.first.containsMatchIn(s) }?.second

private fun catCount(id: String): Int {
    if (Repo.isPublic) return Repo.posts().count { it.optString("field") == id }
    val m = Repo.D.optJSONObject("pcat") ?: return 0; return m.keys().asSequence().count { m.optString(it) == id } }

/** A public network's categories are its fields (org.fields, {id, i, name}, edited on the site in the "net" group):
 *  the panel shows and saves them in the shape the categories use.
 *  */
private fun pubCats(): List<JSONObject> = Repo.fields().map { f -> JSONObject().put("id", f.optString("id")).put("icon", f.optString("i", "category")).put("name", f.optJSONObject("name") ?: JSONObject()) }
private fun pubBody(body: JSONObject): JSONObject {
    val cats = body.optJSONArray("cats") ?: return body
    val fields = JSONArray()
    for (i in 0 until cats.length()) cats.optJSONObject(i)?.let { c -> fields.put(JSONObject().put("id", c.optString("id").lowercase().take(24)).put("i", c.optString("icon", "category")).put("name", c.optJSONObject("name"))) }
    val org = JSONObject((Repo.D.optJSONObject("org") ?: JSONObject()).toString()).put("fields", fields)
    val out = JSONObject().put("org", org)
    body.optJSONArray("extra")?.let { out.put("extra", it) }
    return out
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CategoriesPanel(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var edit by remember { mutableStateOf<JSONObject?>(null) }   // a category being edited; an empty object for a new one
    var del by remember { mutableStateOf<JSONObject?>(null) }
    val cats = if (Repo.isPublic) pubCats() else Repo.list("cats")
    fun send(body: JSONObject) = scope.launch {
        val r = st.io { Repo.saveParts(if (Repo.isPublic) pubBody(body) else body) }.getOrNull()
        st.changed(); st.snack.showSnackbar(if (r?.ok == true) T["set.saved"] else saveReason(r))
    }
    Panel {
        PanelTitle(T["s.cat.title"], Icons.Outlined.Category)
        Line(T["s.cat.sub"])
        Spacer(Modifier.size(6.dp))
        if (cats.isEmpty()) Line(T["s.cat.empty"])
        cats.forEachIndexed { i, c ->
            if (i > 0) HorizontalDivider(color = k.line)
            val n = catCount(c.optString("id"))
            Row(Modifier.fillMaxWidth().clickable { edit = c }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(catIcon(c.optString("icon")), null, tint = k.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.optJSONObject("name")?.optString(T.lang).orEmpty(), style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text)
                    Line(if (n == 1) T["s.cat.posts1"] else T["s.cat.posts", "n" to n])
                }
                Icon(Icons.Outlined.Edit, null, tint = k.muted, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.size(6.dp))
        // the form opens inside the panel, not in a dialog: a phone keyboard covers half of a dialog
        val e = edit
        if (e != null) CatForm(e, cats, close = { edit = null }, onDelete = { del = e; edit = null }, send = { send(it) })
        else KOutlined({ edit = JSONObject() }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text(T["s.cat.add"]) }
    }
    del?.let { c ->
        val id = c.optString("id"); val n = catCount(id)
        val others = cats.filter { it.optString("id") != id }
        var to by remember(c) { mutableStateOf(others.firstOrNull()?.optString("id").orEmpty()) }
        var open by remember { mutableStateOf(false) }
        AlertDialog(onDismissRequest = { del = null }, containerColor = k.solid,
            title = { Text(T["s.cat.delT", "x" to c.optJSONObject("name")?.optString(T.lang).orEmpty()]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (n > 0 && others.isEmpty()) Line(T["s.cat.lastUsed"], k.text)
                    else if (n > 0) {
                        Line(if (n == 1) T["s.cat.delMove1"] else T["s.cat.delMove", "n" to n], k.text)
                        ExposedDropdownMenuBox(open, { open = it }) {
                            OutlinedTextField(others.firstOrNull { it.optString("id") == to }?.optJSONObject("name")?.optString(T.lang).orEmpty(), {}, readOnly = true,
                                label = { Text(T["s.cat.moveTo"]) }, colors = fieldColors(), trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
                            ExposedDropdownMenu(open, { open = false }) {
                                others.forEach { o -> DropdownMenuItem({ Text(o.optJSONObject("name")?.optString(T.lang).orEmpty()) }, { to = o.optString("id"); open = false }) }
                            }
                        }
                    } else Line(T["s.cat.delEmpty"], k.text)
                }
            },
            confirmButton = { if (!(n > 0 && others.isEmpty())) TextButton({
                val arr = JSONArray(); cats.filter { it.optString("id") != id }.forEach { arr.put(it) }
                val body = JSONObject().put("cats", arr)
                if (n > 0 && Repo.isPublic) { val ex = Repo.copyArr("extra"); for (i in 0 until ex.length()) ex.optJSONObject(i)?.takeIf { it.optString("field") == id }?.put("field", to); body.put("extra", ex) }
                else if (n > 0) { val pc = Repo.copyObj("pcat"); pc.keys().asSequence().toList().forEach { if (pc.optString(it) == id) pc.put(it, to) }; body.put("pcat", pc) }
                del = null; send(body)
            }) { Text(T["s.common.delete"], color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ del = null }) { Text(T["cancel"]) } })
    }
}


@Composable
private fun CatForm(c: JSONObject, cats: List<JSONObject>, close: () -> Unit, onDelete: () -> Unit, send: (JSONObject) -> Unit) {
    val k = LocalLook.current
    val isNew = !c.has("id")
    var en by remember(c) { mutableStateOf(c.optJSONObject("name")?.optString("en").orEmpty()) }
    var he by remember(c) { mutableStateOf(c.optJSONObject("name")?.optString("he").orEmpty()) }
    var icon by remember(c) { mutableStateOf(c.optString("icon", "category")) }
    // the icon follows the name while it is typed, until one is picked by hand
    var picked by remember(c) { mutableStateOf(c.optString("icon", "category") != "category") }
    LaunchedEffect(en, he) { if (!picked) icon = catGuess("$en $he") ?: "category" }
    val offered = remember(c) { if (c.optString("icon", "category") in CAT_ICONS) CAT_ICONS else listOf(c.optString("icon")) + CAT_ICONS }
    var err by remember(c) { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(k.rs)).border(1.dp, k.primary.copy(alpha = .5f), RoundedCornerShape(k.rs)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (isNew) T["s.cat.add"] else c.optJSONObject("name")?.optString(T.lang).orEmpty(), style = MaterialTheme.typography.titleSmall, color = k.text)
        OutlinedTextField(en, { en = it }, colors = fieldColors(), label = { Text(T["s.common.nameEn"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
        OutlinedTextField(he, { he = it }, colors = fieldColors(), label = { Text(T["s.common.nameHe"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl))
        Text(T["s.cat.icon"], style = MaterialTheme.typography.labelLarge, color = k.muted)
        offered.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { ic ->
                    val on = ic == icon
                    Icon(catIcon(ic), ic, tint = if (on) k.primary else k.text, modifier = Modifier.size(44.dp).clip6()
                        .border(if (on) 2.dp else 1.dp, if (on) k.primary else k.line, RoundedCornerShape(10.dp)).clickable { icon = ic; picked = true }.padding(10.dp))
                }
            }
        }
        if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KButton({
                val e = en.trim(); val h = he.trim()
                val norm = { s: String -> s.trim().lowercase() }
                when {
                    e.isEmpty() || h.isEmpty() -> err = T["s.common.required"]
                    cats.any { it.optString("id") != c.optString("id") && (norm(it.optJSONObject("name")?.optString("he").orEmpty()) == norm(h) || norm(it.optJSONObject("name")?.optString("en").orEmpty()) == norm(e)) } -> err = T["s.cat.dup"]
                    else -> {
                        val arr = JSONArray(); cats.forEach { arr.put(JSONObject(it.toString())) }
                        val name = JSONObject().put("en", e).put("he", h)
                        if (isNew) arr.put(JSONObject().put("id", "c" + java.lang.Long.toString(System.currentTimeMillis(), 36)).put("icon", icon).put("name", name))
                        else for (i in 0 until arr.length()) arr.optJSONObject(i)?.takeIf { it.optString("id") == c.optString("id") }?.put("name", name)?.put("icon", icon)
                        close(); send(JSONObject().put("cats", arr))
                    }
                }
            }, Modifier.weight(1f)) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["set.save"]) }
            TextButton(close) { Text(T["cancel"]) }
        }
        if (!isNew) TextButton(onDelete) { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error); Spacer(Modifier.width(4.dp)); Text(T["s.common.delete"], color = MaterialTheme.colorScheme.error) }
    }
}

private fun Modifier.clip6() = this.clip(RoundedCornerShape(10.dp))

/** The accessibility coordinator (shown in the accessibility statement), and the statement itself. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun A11yPanel(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val a = Repo.D.optJSONObject("org")?.optJSONObject("a11y") ?: JSONObject()
    var name by remember { mutableStateOf(a.optString("name")) }
    var phone by remember { mutableStateOf(a.optString("phone")) }
    var email by remember { mutableStateOf(a.optString("email")) }
    var date by remember { mutableStateOf(a.optString("date")) }
    var show by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    val badMail = email.isNotBlank() && !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$").matches(email.trim())
    Panel {
        PanelTitle(T["s.ax.set"], Icons.Outlined.Accessibility)
        Line(T["s.ax.setH"])
        Spacer(Modifier.size(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it.take(120) }, colors = fieldColors(), label = { Text(T["s.ax.f.name"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
            OutlinedTextField(phone, { phone = it.take(120) }, colors = fieldColors(), label = { Text(T["s.ax.f.phone"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
            OutlinedTextField(email, { email = it.take(120) }, colors = fieldColors(), label = { Text(T["s.ax.f.email"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                isError = badMail, supportingText = if (badMail) { { Text(T["s.acc.badMail"]) } } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
            // a real date field (a tap opens the phone's calendar; shown as 6/12/2026, kept as
            // 2026-12-06 as on the site; an older date typed by hand is read too
            Box(Modifier.fillMaxWidth()) {
                OutlinedTextField(axShow(date), {}, readOnly = true, colors = fieldColors(), label = { Text(T["s.ax.f.date"]) }, singleLine = true,
                    trailingIcon = { Icon(Icons.Outlined.CalendarMonth, null) }, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                Box(Modifier.matchParentSize().clickable { pickDate = true })
            }
            KButton({
                val x = JSONObject()
                listOf("name" to name, "phone" to phone, "email" to email, "date" to date).forEach { (f, v) -> if (v.isNotBlank()) x.put(f, v.trim().take(120)) }
                val o = Repo.changeKey("org") { it.put("a11y", x) }
                scope.launch { val r = st.io { Repo.saveKey("org", o) }.getOrNull(); st.changed(); st.snack.showSnackbar(if (r?.ok == true) T["set.saved"] else saveReason(r)) }
            }, Modifier.fillMaxWidth(), enabled = !badMail) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text(T["set.save"]) }
            KOutlined({ show = true }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Description, null); Spacer(Modifier.width(6.dp)); Text(T["s.ax.stmt"]) }
        }
    }
    if (show) A11yStatement { show = false }
    if (pickDate) {
        val utc = java.util.TimeZone.getTimeZone("UTC")
        val iso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { timeZone = utc }
        val now = System.currentTimeMillis()
        val ds = rememberDatePickerState(initialSelectedDateMillis = axIso(date).takeIf { it.isNotEmpty() }?.let { runCatching { iso.parse(it)?.time }.getOrNull() } ?: now,
            selectableDates = object : SelectableDates { override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= now })
        DatePickerDialog(onDismissRequest = { pickDate = false },
            confirmButton = { TextButton({ ds.selectedDateMillis?.let { date = iso.format(java.util.Date(it)) }; pickDate = false }) { Text(T["s.r22.ok"]) } },
            dismissButton = { TextButton({ pickDate = false }) { Text(T["cancel"]) } }) { DatePicker(ds) }
    }
}

/** A date as the site keeps it (2026-12-06), also from one typed by hand before (or 6/12/2026). */
fun axIso(v: String): String {
    val s = v.trim()
    if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(s)) return s
    val m = Regex("^(\\d{1,2})[./](\\d{1,2})[./](\\d{4})$").find(s) ?: return ""
    return "${m.groupValues[3]}-${m.groupValues[2].padStart(2, '0')}-${m.groupValues[1].padStart(2, '0')}"
}

/** A date shown with slashes, day first: 6/12/2026. */
fun axShow(v: String): String {
    val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").find(axIso(v)) ?: return v
    return "${m.groupValues[3].toInt()}/${m.groupValues[2].toInt()}/${m.groupValues[1]}"
}

/** The accessibility statement, the same text as the site's (axStatement), with the coordinator's details. */
@Composable
fun A11yStatement(close: () -> Unit) {
    val k = LocalLook.current
    val a = Repo.D.optJSONObject("org")?.optJSONObject("a11y") ?: JSONObject()
    val has = listOf("name", "phone", "email").any { a.optString(it).isNotBlank() }
    // the whole screen, with a back arrow, not a window with margins
    androidx.compose.ui.window.Dialog(onDismissRequest = close, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(k.bg).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(close) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, T["s.common.close"], tint = k.text) }
                Text(T["s.ax.s.t"], style = MaterialTheme.typography.titleLarge.copy(textDirection = Auto), color = k.text)
            }
            HorizontalDivider(color = k.line)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val h = @Composable { s: String -> Text(T[s], style = MaterialTheme.typography.titleMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.padding(top = 6.dp)) }
                val p = @Composable { s: String -> Text(T[s], style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text) }
                p("s.ax.s.p1"); h("s.ax.s.h1"); p("s.ax.s.p2"); h("s.ax.s.h2")
                (1..4).forEach { Text("• " + T["s.ax.s.l$it"], style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text) }
                h("s.ax.s.h3"); p("s.ax.s.p3"); h("s.ax.s.h4")
                if (has) listOf("name", "phone", "email").map { a.optString(it) }.filter { it.isNotBlank() }.forEach {
                    Text(it, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.primary) }
                else p("s.ax.s.none")
                p("s.ax.s.p4")
                if (a.optString("date").isNotBlank()) Line(T["s.ax.s.date", "d" to axShow(a.optString("date"))])
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
