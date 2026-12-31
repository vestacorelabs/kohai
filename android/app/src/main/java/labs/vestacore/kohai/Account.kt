package labs.vestacore.kohai

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/*
 * What used to send people to the site around signing in, now in the app: choosing a password after a temporary one,
 * signing up to a public network, and confirming the email with the code.
 */

/** Why the server refused a password, in the site's words. */
fun pwRefusal(e: String): String = when {
    e.contains("length") -> T["s.pw.why.length", "n" to (Repo.D.optJSONObject("org")?.optInt("pwMin", 10) ?: 10)]
    e.contains("common") -> T["s.pw.why.common"]
    e.contains("simple") -> T["s.pw.why.simple"]
    else -> T.words(e)
}

/** After a temporary password: a new one, saved the way the site saves it (the person's own record with the password). */
@Composable
fun NewPasswordForm(st: AppState, done: (String) -> Unit) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var a by remember { mutableStateOf("") }; var b by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    Text(T["s.pw.why"] + " " + T["must.new"], color = k.text)
    listOf(Triple(T["mine.pwNew"], a) { v: String -> a = v; err = "" }, Triple(T["mine.pwNew2"], b) { v: String -> b = v; err = "" }).forEach { (l, v, set) ->
        OutlinedTextField(v, set, colors = fieldColors(), label = { Text(l) }, singleLine = true, modifier = Modifier.fillMaxWidth().fillAs(androidx.compose.ui.autofill.ContentType.NewPassword),
            visualTransformation = PasswordVisualTransformation(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
    }
    if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
    KButton({
        if (a != b) { err = T["mine.pwSame"]; return@KButton }
        busy = true
        scope.launch {
            val r = st.io { setFirstPassword(a) }.getOrNull()
            busy = false
            if (r?.ok == true) done(a) else err = if (r == null) T["srv.off"] else pwRefusal(r.json?.optJSONArray("errors")?.optString(0) ?: r.err())
        }
    }, Modifier.fillMaxWidth(), enabled = !busy, blank = a.isEmpty() || b.isEmpty()) { Text(T["mine.pwGo"]) }
}

/** The person's own record goes back with the new password and without the "must change" mark. */
fun setFirstPassword(pw: String): Res {
    val me = Net.get("/api/me").json?.optString("me") ?: return Res(401, null)
    val s = Net.get("/api/state")
    val users = s.json?.optJSONObject("D")?.optJSONArray("users") ?: return s
    val out = JSONArray(users.toString())
    for (i in 0 until out.length()) out.optJSONObject(i)?.takeIf { it.optString("id") == me }?.put("pw", pw)?.put("mustChange", false)
    return Net.post("/api/state", JSONObject().put("base", s.json.optInt("v")).put("D", JSONObject().put("users", out)).put("partial", 1))
}

/** Signing up to a public network: a name, a personal email and a password; the code comes by email. */
@Composable
fun RegisterPage(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }; var mail by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }; var role by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }; var pw2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    // the terms are ticked, then the code from the email, then the account (public_block.js)
    var terms by remember { mutableStateOf(false) }
    var pend by remember { mutableStateOf("") }; var code by remember { mutableStateOf("") }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    fun openPage(path: String) = try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(Net.base.trimEnd('/') + path))) } catch (_: Exception) {}
    fun refusal(r: Res?): String {
        val key = r?.json?.optJSONObject("error")?.optString("key") ?: r?.json?.optString("error") ?: ""
        return when { r == null -> T["srv.off"]; key.startsWith("pw.why") -> pwRefusal(key); r.code == 429 -> T["login.slow"]
            else -> T["s.$key"].takeIf { !it.startsWith("s.") } ?: T.words(key) }
    }
    if (pend.isNotEmpty()) { Gate { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(T["s.pn.codeT"], style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(T["s.pn.codeP", "m" to "\u2066" + mail.trim() + "\u2069"], style = MaterialTheme.typography.bodyMedium, color = k.muted)
        OutlinedTextField(code, { code = it.filter { c -> c.isDigit() }.take(6); err = "" }, colors = fieldColors(), label = { Text(T["s.pn.vfCode"]) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
        if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
        KButton({ busy = true; scope.launch {
            val r = st.io { Net.post("/api/pub/register/code", JSONObject().put("pending", pend).put("code", code)) }.getOrNull()
            if (r?.ok == true) {
                val w = st.io { Net.get("/api/me") }.getOrNull()
                st.io { Repo.signOut(); Repo.setMe(w?.json?.optString("me") ?: "", "public") }
                st.sync(); busy = false; st.reset(Screen.Main()); st.afterSignIn()
            } else { busy = false; err = refusal(r) }
        } }, Modifier.fillMaxWidth(), enabled = !busy && code.length == 6) { Text(T["s.pn.codeGo"]) }
        TextButton({ scope.launch { val r = st.io { Net.post("/api/pub/register/again", JSONObject().put("pending", pend)) }.getOrNull(); err = if (r?.ok == true) T["s.pn.codeSent"] else refusal(r) } }, Modifier.fillMaxWidth()) { Text(T["s.pn.codeAgain"]) }
        TextButton({ pend = ""; code = ""; err = "" }, Modifier.fillMaxWidth()) { Text(T["s.pn.back"]) }
    } }; return }
    // the same frame as signing in: the logo over one card, with the title in it
    // 
    Gate {
        Box {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(T["s.pn.regT"], style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text(T["s.pn.regLead"], style = MaterialTheme.typography.bodyMedium, color = k.muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                OutlinedTextField(name, { name = it.take(60); err = "" }, colors = fieldColors(), label = { Text(T["s.pn.name"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                OutlinedTextField(mail, { mail = it.take(254); err = "" }, colors = fieldColors(), label = { Text(T["s.pn.mail"]) }, singleLine = true, modifier = Modifier.fillMaxWidth().fillAs(androidx.compose.ui.autofill.ContentType.NewUsername, androidx.compose.ui.autofill.ContentType.EmailAddress),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                OutlinedTextField(company, { company = it.take(80) }, colors = fieldColors(), label = { Text(T["s.join.company"]) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
                JobField(role, T["s.join.role"], Modifier.fillMaxWidth()) { t, _ -> role = t }
                Text(T["s.join.sub"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                listOf(Triple(T["login.pw"], pw) { v: String -> pw = v; err = "" }, Triple(T["mine.pwNew2"], pw2) { v: String -> pw2 = v; err = "" }).forEach { (l, v, set) ->
                    OutlinedTextField(v, set, colors = fieldColors(), label = { Text(l) }, singleLine = true, modifier = Modifier.fillMaxWidth().fillAs(androidx.compose.ui.autofill.ContentType.NewPassword),
                        visualTransformation = PasswordVisualTransformation(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(terms, { terms = it; err = "" })
                    Text(T["s.pn.terms", "p" to T["s.pn.termsP"], "t" to T["s.pn.termsT"]], style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton({ openPage("/privacy-policy") }) { Text(T["s.pn.termsP"]) }
                    TextButton({ openPage("/terms-of-use") }) { Text(T["s.pn.termsT"]) }
                }
                if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
                KButton({
                    if (pw != pw2) { err = T["s.pn.pwDiff"]; return@KButton }
                    if (!terms) { err = T["s.pn.needTerms"]; return@KButton }
                    busy = true
                    scope.launch {
                        val r = st.io { Net.post("/api/pub/register", JSONObject().put("name", name.trim()).put("email", mail.trim()).put("password", pw)
                            .put("company", company.trim()).put("role", role.trim()).put("lang", T.lang).put("terms", true)) }.getOrNull()
                        busy = false
                        if (r?.ok == true && r.json?.optString("pending").orEmpty().isNotEmpty()) { pend = r.json!!.optString("pending"); err = "" }
                        else err = refusal(r)
                    }
                }, Modifier.fillMaxWidth(), enabled = !busy, blank = name.isBlank() || mail.isBlank() || pw.isEmpty()) { Text(T["s.pn.regGo"]) }
                TextButton({ st.back() }, Modifier.fillMaxWidth()) { Text(T["s.pn.back"]) }
            }
        }
    }
}

