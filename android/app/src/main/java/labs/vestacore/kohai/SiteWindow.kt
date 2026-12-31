package labs.vestacore.kohai

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.net.http.SslCertificate
import android.net.http.SslError
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.ContentValues
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

/*
 * A window of the site inside the app, for the organization settings that are rarely used. It signs in with the app's own session and trusts only the certificate the app pinned for the server, so it
 * never opens the browser. The site's own top bar is hidden (the app has its bar), and the page scrolls to the section.
 */

/** The sections of the site's organization settings, by the site's own title keys, in the site's order. */
// the encrypted backup is part of the one backup card now, as on the site
val SITE_SECTIONS = listOf("r10.aboutT", "r10.jobsT", "own.t", "pk.t", "cat.title", "ax.s.h4", "an.t", "set.s.posts", "side.path", "r10.secT", "set.s.media",
    "pub.title", "sx.secT", "sx.privT", "pv.sec", "px.t", "srv.mailT", "r9.mailSet", "mdm.t", "srv.siteT", "set.s.backup", "lic.title", "sec.t", "rs.t", "sr.t")

/** Sections the app draws itself (OrgNative.kt), so they are not offered as the site's page. */
// the site address and the public network have panels of their own in the app's settings too, so "More settings" does
// not offer them a second time
val NATIVE_SECTIONS = setOf("cat.title", "ax.s.h4", "srv.siteT", "pub.title")

private fun der(c: SslCertificate): X509Certificate? = try {
    if (android.os.Build.VERSION.SDK_INT >= 29) c.x509Certificate
    else SslCertificate.saveState(c).getByteArray("x509-certificate")?.let {
        CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(it)) as X509Certificate }
} catch (e: Exception) { null }

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SiteWindow(st: AppState, path: String, section: String) {
    val k = LocalLook.current
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    val base = Net.base
    val host = Uri.parse(base).host ?: ""
    val pin = Prefs(KohaiApp.ctx).pin(authority(Uri.parse(base)))
    // the title the page is scrolled to, in the language the site shows (the account's, the same as the app's)
    // the backup card is titled "Backup and restore" on the site now (one card, the encrypted backup inside it)
    val key = section.substringBefore('#').let { if (it == "set.s.backup") "r22.g.bk" else it }
    val title = T["s.$key"].takeIf { !it.startsWith("s.") } ?: ""
    val rdId = section.substringAfter('#', "")
    val psetK = if (section.startsWith("pset:")) section.removePrefix("pset:") else ""  // a public network's group  // a readiness item: the site's own jump (rdJump) finds its card
    // a file the page asks for (the logo, a backup to restore): the phone's own file picker (the
    // logo did not upload, since a window inside the app has no picker unless the app gives it one)
    var pending by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        pending?.onReceiveValue(u?.let { arrayOf(it) }); pending = null }
    // the phone's back key goes back inside the window first, as in a browser, and closes it only at its first page
    // (back should return to where the person was, not start again)
    var web by remember { mutableStateOf<WebView?>(null) }
    var canBack by remember { mutableStateOf(false) }
    var pageAsk by remember { mutableStateOf<PageAsk?>(null) }
    androidx.activity.compose.BackHandler(enabled = canBack) { web?.let { if (it.canGoBack()) it.goBack() else st.back() } }
    // a question of the page (confirm, alert), answered once, in the same window as the app's own questions
    pageAsk?.let { q ->
        val answer = { yes: Boolean -> pageAsk = null; q.done(yes) }
        // the question as a title and the rest as the text, as the app's own questions are laid out ; a delete, a reset or a restore says so on its button, in the warning color
        val cut = q.text.indexOfFirst { it == '?' || it == '\u061F' }
        val title = if (q.cancel && cut in 1 until q.text.length) q.text.substring(0, cut + 1).trim() else ""
        val body = if (title.isNotEmpty()) q.text.substring(cut + 1).trim() else q.text
        val act = Regex("^(למחוק|לאפס|לשחזר|Delete|Reset|Restore)", RegexOption.IGNORE_CASE).find(title)?.value?.lowercase()
        val actLabel = when (act) { "למחוק", "delete" -> T["s.common.delete"]; "לאפס", "reset" -> T["s.steps.reset"]; "לשחזר", "restore" -> T["s.rs.go"]; else -> null }
        androidx.compose.material3.AlertDialog(onDismissRequest = { answer(false) }, containerColor = k.solid,
            title = if (title.isNotEmpty()) ({ androidx.compose.material3.Text(title, color = k.text, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content)) }) else null,
            text = if (body.isNotEmpty()) ({ androidx.compose.material3.Text(body, color = k.text, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content)) }) else null,
            confirmButton = { androidx.compose.material3.TextButton({ answer(true) }) {
                androidx.compose.material3.Text(actLabel ?: T["s.r22.ok"], color = if (act != null) k.warn else androidx.compose.ui.graphics.Color.Unspecified) } },
            dismissButton = if (q.cancel) ({ androidx.compose.material3.TextButton({ answer(false) }) { androidx.compose.material3.Text(T["cancel"]) } }) else null)
    }
    Box(Modifier.fillMaxSize()) {
        AndroidView(modifier = Modifier.fillMaxSize(), update = { canBack = it.canGoBack() }, factory = { c ->
            // the app's session cookie, so the window is signed in as the app is
            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(true)
            Prefs(c).cookie.split("; ").filter { it.contains("=") }.forEach { cm.setCookie(base, "$it; Path=/; Secure; HttpOnly") }
            cm.flush()
            WebView(c).apply {
                web = this
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // the window is part of the app, not one of the account's open browser pages (the server's limit of 2)
                settings.userAgentString = settings.userAgentString + " KohaiApp/1"
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                // confirm() and alert() of the page show as the phone's dialogs (without this, confirm() answered "no"
                // and a delete or a reset in the page did nothing), and a file input opens the picker
                webChromeClient = object : WebChromeClient() {
                    // the page's alert() and confirm() in the account's language and direction. Android's own window
                    // has a title "The page at … says" and buttons in the phone's language, so an English phone showed
                    // English in the middle of a Hebrew page
                    // the app's own window, as every other question in the app (deleting a
                    // backup showed the phone's gray window, "not the same as all the other dialogs in the app")
                    private fun ask(view: WebView, message: String?, cancel: Boolean, done: (Boolean) -> Unit): Boolean {
                        pageAsk = PageAsk(message ?: "", cancel, done); return true
                    }
                    override fun onJsAlert(view: WebView, url: String?, message: String?, result: android.webkit.JsResult): Boolean =
                        ask(view, message, false) { result.confirm() }
                    override fun onJsConfirm(view: WebView, url: String?, message: String?, result: android.webkit.JsResult): Boolean =
                        ask(view, message, true) { if (it) result.confirm() else result.cancel() }
                    override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                        pending?.onReceiveValue(null); pending = cb
                        val types = params.acceptTypes.flatMap { it.split(",") }.map { it.trim() }.filter { it.isNotEmpty() }
                        val mimes = if (types.isEmpty() || types.any { !it.contains("/") }) arrayOf("*/*") else types.toTypedArray()
                        return try { picker.launch(mimes); true } catch (e: Exception) { pending = null; false }
                    }
                }
                // a file the page gives (a backup, a QR sticker, an export) is saved to the phone's Downloads
                addJavascriptInterface(object {
                    @JavascriptInterface fun save(name: String, dataUrl: String) {
                        val ok = try { saveDownload(c, name, dataUrl) } catch (e: Exception) { false }
                        post { Toast.makeText(c, if (ok) T["s.r22.dl.ok", "x" to name] else T["s.r22.dl.fail"], Toast.LENGTH_LONG).show() }
                    }
                }, "KohaiFiles")
                webViewClient = object : WebViewClient() {
                    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                        // only the certificate the app pinned for this server, never any other
                        val x = der(error.certificate)
                        if (pin != null && x != null && Uri.parse(error.url).host == host && Net.fingerprint(x) == pin) handler.proceed() else { handler.cancel(); failed = true }
                    }
                    override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                        val u = req.url
                        if (u.host == host && u.scheme == "https") return false
                        try { c.startActivity(Intent(Intent.ACTION_VIEW, u)) } catch (_: Exception) {}
                        return true
                    }
                    override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) { canBack = view.canGoBack() }
                    // the page's own requests carry the phone's id and address too (Device.kt), as the app's do: a delete
                    // or a restore made in this window is logged with the phone it came from
                    override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) { view.evaluateJavascript(deviceJs(), null) }
                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript(deviceJs(), null)
                        loading = false
                        val js = """(function(){try{var s=document.createElement('style');
                            s.textContent='header.topbar{display:none!important}#axBtn,.r20ax,.axskip{display:none!important}body{background:transparent}#root section,#root .rdhit{scroll-margin-top:12px!important}';
                            document.head.appendChild(s);
                            if(!window.__kdl){window.__kdl=1;var ck=HTMLAnchorElement.prototype.click;HTMLAnchorElement.prototype.click=function(){
                              if(this.hasAttribute('download')&&this.href){var n=this.getAttribute('download')||'kohai-file',h=this.href;
                                fetch(h,{credentials:'same-origin'}).then(function(r){return r.blob()}).then(function(b){var fr=new FileReader();fr.onload=function(){KohaiFiles.save(n,fr.result)};fr.readAsDataURL(b)});return}
                              return ck.apply(this,arguments)}}
                            var t=${JSONObject.quote(title)};
                            var rd=${JSONObject.quote(rdId)};
                            var ps=${JSONObject.quote(psetK)};
                            if(ps){var tryPs=function(n){if(typeof psetGo==='function'&&document.querySelector('.pset')){psetGo(ps);scrollTo(0,0)}else if(n>0)setTimeout(function(){tryPs(n-1)},250)};tryPs(20);return}
                            if(rd&&typeof rdJump==='function'){try{sessionStorage.setItem('inf.goto',rd)}catch(e){};rdJump();return}
                            // the exact title first (a card's own heading, then a row's title), and only then a title that
                            // contains it; the jump is made again while the page settles (pictures and late parts move it), and
                            // stops as soon as the person scrolls (it landed on the card next to it)
                            var clean=function(e){return e.textContent.replace(/\s+/g,' ').trim()};
                            // a heading's own words, without its icon and without the explanation written inside it: its
                            // heading also holds its explanation
                            var own=function(e){return [].slice.call(e.childNodes).filter(function(n){return n.nodeType===3}).map(function(n){return n.textContent}).join(' ').replace(/\s+/g,' ').trim()};
                            var find=function(){if(!t)return null;var all=[].slice.call(document.querySelectorAll('h2,h3,h4,.setrow b,summary'));
                              var inSec=function(e){return !!e.closest('section,.panel')};
                              return all.find(function(e){return inSec(e)&&own(e)===t})||all.find(function(e){return clean(e)===t})
                                ||all.find(function(e){return inSec(e)&&own(e).indexOf(t)===0})||all.find(function(e){var x=clean(e);return x.length<t.length+24&&x.indexOf(t)>=0})};
                            var moved=false;['touchstart','wheel'].forEach(function(ev){addEventListener(ev,function(){moved=true},{once:true,passive:true})});
                            var mark=function(h){var p=h.closest('section,.panel,.setrow')||h;p.style.outline='2px solid var(--primary)';p.style.outlineOffset='3px';
                              setTimeout(function(){p.style.outline=''},4000)};
                            // a section inside a closed part (the site's "Advanced settings") is opened first
                            var go=function(n,done){if(moved)return;var h=find();
                              if(h){var dd=h.closest('details');while(dd){if(!dd.open)dd.open=true;dd=dd.parentElement&&dd.parentElement.closest('details')}
                                var p=h.closest('section,.panel')||h;var y=p.getBoundingClientRect().top+scrollY-12;scrollTo(0,Math.max(0,y));
                                if(!done){mark(p);[400,900,1600,2600].forEach(function(ms){setTimeout(function(){go(0,1)},ms)})}}
                              else if(n>0)setTimeout(function(){go(n-1)},250)};go(16)}catch(e){}})();"""
                        view.evaluateJavascript(js, null)
                    }
                }
                loadUrl("$base/$path")
            }
        })
        if (loading) LinearProgressIndicator(Modifier.align(Alignment.TopCenter), color = k.primary, trackColor = k.line)
        if (failed) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(T["srv.off"], color = k.muted) }
    }
}


/** Writes a file the page gave (a data: URL) to the phone's Downloads folder. */
private fun saveDownload(c: android.content.Context, name: String, dataUrl: String): Boolean {
    val i = dataUrl.indexOf(",")
    if (!dataUrl.startsWith("data:") || i < 0) return false
    val head = dataUrl.substring(5, i)
    val mime = head.substringBefore(";").ifBlank { "application/octet-stream" }
    val bytes = if (head.endsWith(";base64")) Base64.decode(dataUrl.substring(i + 1), Base64.DEFAULT) else Uri.decode(dataUrl.substring(i + 1)).toByteArray()
    val safe = name.replace(Regex("[^\\p{L}\\p{N} ._-]"), "_").take(120).ifBlank { "kohai-file" }
    if (android.os.Build.VERSION.SDK_INT >= 29) {
        val v = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME, safe); put(MediaStore.Downloads.MIME_TYPE, mime) }
        val u = c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: return false
        c.contentResolver.openOutputStream(u)?.use { it.write(bytes) } ?: return false
    } else {
        val dir = c.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: return false
        java.io.File(dir, safe).writeBytes(bytes)
    }
    return true
}


/** A confirm() or alert() of a page shown in the app's own window. */
internal class PageAsk(val text: String, val cancel: Boolean, val done: (Boolean) -> Unit)

/** Wraps the page's fetch so every request adds the two device headers; once per page. */
internal fun deviceJs(): String {
    val h = Device.headers().joinToString(",") { (k, v) -> "['" + k + "','" + v.replace(Regex("[^A-Za-z0-9.:-]"), "") + "']" }
    return "(function(){if(window.__kdev)return;window.__kdev=1;var H=[" + h + "];var f=window.fetch;window.fetch=function(u,o){o=o||{};" +
        "var x=new Headers(o.headers||{});H.forEach(function(p){x.set(p[0],p[1])});o.headers=x;return f.call(this,u,o)}})();"
}
