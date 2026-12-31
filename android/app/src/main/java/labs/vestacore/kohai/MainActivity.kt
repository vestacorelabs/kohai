package labs.vestacore.kohai

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.launch

class KohaiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ctx = this
        Net.init(this)
        Net.watch(this)
        Repo.init(this)
        T.follow(Repo.meUser()?.optString("lang"))
        Notes.channels(this)
        Notes.schedule(this)
    }
    companion object { lateinit var ctx: Context }
}

class MainActivity : ComponentActivity() {
    private val st = AppState()

    private val scanner = registerForActivityResult(ScanContract()) { r -> r.contents?.let { route(Uri.parse(it.trim()), fromScan = true) } }
    /** A sign-in code from a picture in the gallery. */
    private val fromGallery = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u == null) return@registerForActivityResult
        lifecycleScope.launch {
            val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { qrInPicture(this@MainActivity, u) }
            if (text != null) route(Uri.parse(text.trim()), fromScan = true) else st.snack.showSnackbar(T["login.galleryNone"])
        }
    }
    private val notifyPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { st.changed() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        st.scan = {
            scanner.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setBeepEnabled(false).setOrientationLocked(false).setPrompt("")
                .setCaptureActivity(ScanActivity::class.java))
        }
        st.scanImage = { fromGallery.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        st.askNotify = {
            Prefs(this).askedNotify = true
            if (Build.VERSION.SDK_INT >= 33) notifyPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        st.serverLocked = Connect.applyManaged(this)
        // the first screen is chosen before anything is drawn. It was chosen a moment after the first frame, so the app
        // drew the "server" screen for an instant and then moved to the real one with the screens' animation: on a
        // phone it looked like the app opened and refreshed at once
        if (st.stack.isEmpty()) st.reset(if (Net.base.isEmpty()) Screen.Server else if (Repo.signedIn) Screen.Main() else Screen.Login)
        Motion.attach(this)
        setContent {
            KohaiTheme(st.look, st.theme) {
                val k = LocalLook.current
                // the status and navigation bars in the look's background, with icons that can be seen on it
                LaunchedEffect(k.dark, k.bg) {
                    // see-through system bars: the look's background runs under them instead of a solid band
                    val clear = android.graphics.Color.TRANSPARENT
                    enableEdgeToEdge(
                        statusBarStyle = if (k.dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear),
                        navigationBarStyle = if (k.dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear))
                    if (android.os.Build.VERSION.SDK_INT >= 29) { window.isNavigationBarContrastEnforced = false; window.isStatusBarContrastEnforced = false }
                }
                // a text field lets go (and the keyboard closes) when the page is scrolled by hand or another screen
                // opens (buttons, chips and switches do the same (blankGuard, KChip, SwitchRow)
                val fm = androidx.compose.ui.platform.LocalFocusManager.current
                LaunchedEffect(st.stack.lastOrNull(), st.stack.size) { fm.clearFocus() }
                Surface(Modifier.fillMaxSize().drawBehind { lookBackground(k) }, color = Color.Transparent, contentColor = k.text) {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().safeDrawingPadding()
                        .letGoOnDrag(fm)) { KohaiRoot(st) }
                }
            }
        }
        intent?.data?.let { route(it, fromScan = false) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.let { route(it, fromScan = false) }
    }

    override fun onResume() {
        super.onResume()
        Motion.read(this)
        Thread { Net.ping() }.start()  // back to the app: is the server still there
        // the organization may change the managed configuration while the app is closed
        val was = Net.base
        st.serverLocked = Connect.applyManaged(this)
        if (Net.base.isNotEmpty() && !was.equals(Net.base, ignoreCase = true)) { Repo.signOut(); st.reset(Screen.Login) }
        // the first time something arrives, the reason for the permission is shown in the notifications tab
        if (Repo.signedIn) lifecycleScope.launch { st.sync() }
    }

    /**
     * kohai://<server>/<path> from the site's "open in the app" button or a notification, and https addresses from
     * a QR sticker. The server is the same as the saved one: open inside. A server the app does not know yet
     * (the first time): it is saved and the person signs in to it. Another site: the browser.
     */
    private fun route(u: Uri, fromScan: Boolean, confirmed: Boolean = false) {
        // a link or a sticker of the person's other account (the organization, while the public network is open, or the
        // other way): the app moves there and opens it, both sign-ins stay
        val other = if (u.scheme == "kohai" && u.host == "setup") normalizeServer(u.getQueryParameter("s").orEmpty()) else if (u.scheme == "kohai" || u.scheme == "https") "https://" + authority(u) else null
        if (other != null && !st.serverLocked && !Net.base.equals(other, ignoreCase = true) && Twin.isServer(other)) {
            lifecycleScope.launch {
                if (Twin.org != null) st.goOrg() else st.goPublic(link = false)
                if (Net.base.equals(other, ignoreCase = true)) route(u, fromScan, confirmed)
            }
            return
        }
        // the setup link or QR from the site: the server and its certificate in one step
        if (u.scheme == "kohai" && u.host == "setup") {
            if (st.serverLocked) { lifecycleScope.launch { st.snack.showSnackbar(T["scan.locked"]) }; return }
            // to a server other than this phone's: ask before moving, from a link and from a scanned code alike. A setup
            // code stuck over an equipment sticker moved the app to another server with no question, where the person
            // would then type the password
            val target = normalizeServer(u.getQueryParameter("s").orEmpty())
            // and before the first server too when it came from outside (a link in a message, not the app's own scanner):
            // it would otherwise set a stranger's server with no question
            val first = Net.base.isEmpty() && !fromScan
            if (!confirmed && target != null && st.switchTo == null && (first || (Net.base.isNotEmpty() && !target.equals(Net.base, ignoreCase = true)))) {
                st.applyLink = { x -> route(x, fromScan = true, confirmed = true) }; st.switchTo = u; return
            }
            val was = Net.base
            if (Connect.fromLink(u) != null) {
                if (!was.equals(Net.base, ignoreCase = true)) { Repo.signOut(); st.reset(Screen.Login) }
                else if (!Repo.signedIn) st.reset(Screen.Login)
                // a sign-in QR also carries the user name and the first password: used only when nobody is signed in here
                val tk = u.getQueryParameter("t").orEmpty()
                if (tk.isNotEmpty() && !Repo.signedIn) st.handoff = tk
                val qu = u.getQueryParameter("u").orEmpty(); val qp = u.getQueryParameter("p").orEmpty()
                if (qu.isNotEmpty() && qp.isNotEmpty()) {
                    if (Repo.signedIn) lifecycleScope.launch { st.snack.showSnackbar(T["login.scanOut"]) } else st.quickLogin = qu to qp
                }
            }
            else lifecycleScope.launch { st.snack.showSnackbar(T["srv.bad"]) }
            return
        }
        // kohai://app or kohai://open: just the app, where it was (a link with no server in it)
        if (u.scheme == "kohai" && (u.host.isNullOrEmpty() || u.host == "app" || u.host == "open")) {
            if (st.stack.isEmpty()) st.reset(if (Net.base.isEmpty()) Screen.Server else if (Repo.signedIn) Screen.Main() else Screen.Login)
            return
        }
        val host = (u.host ?: return) + (if (u.port > 0) ":${u.port}" else "")
        val server = "https://$host"
        if (u.scheme != "kohai" && u.scheme != "https") {
            if (fromScan) lifecycleScope.launch { st.snack.showSnackbar(T["scan.notOurs", "u" to u.toString()]) }
            return
        }
        if (Net.base.isEmpty() || (st.top == Screen.Server)) {
            if (!confirmed && !fromScan && st.switchTo == null) {
                st.applyLink = { x -> route(x, fromScan, confirmed = true) }; st.switchTo = u; return
            }
            Prefs(this).server = server; Net.forgetSession(); st.reset(Screen.Login); return
        }
        if (!Net.base.equals(server, ignoreCase = true)) {
            if (u.scheme == "https") startActivity(Intent(Intent.ACTION_VIEW, u))
            else lifecycleScope.launch { st.snack.showSnackbar(T["scan.notOurs", "u" to server]) }
            return
        }
        if (!Repo.signedIn) { st.reset(Screen.Login); return }
        val path = (u.encodedPath ?: "").trimStart('/') + (u.encodedQuery?.let { "?$it" } ?: "") + (u.encodedFragment?.let { "#$it" } ?: "")
        if (st.stack.isEmpty()) st.reset(Screen.Main())
        intent?.getStringExtra("note")?.let { id -> lifecycleScope.launch { st.io { Net.post("/api/notes/read", org.json.JSONObject().put("ids", org.json.JSONArray().put(id))) } } }
        // the notification itself, so it opens where it belongs, as a tap in the bell's list (openNote, Screens.kt)
        val note = intent?.getStringExtra("noteJson")?.let { runCatching { org.json.JSONObject(it) }.getOrNull() }
        if (note != null) openNote(st, note) else openLink(st, path)
    }
}

/**
 * The text of a QR code in a picture, or null. The picture is read smaller than it is: a 50 or 200 megapixel photo does
 * not fit in the memory of a small phone, and a code reads better without the noise. A code that is a small part of a
 * large photo gets a second, larger reading.
 */
fun qrInPicture(ctx: Context, u: Uri): String? {
    val size = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    try { ctx.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it, null, size) } } catch (e: Exception) { return null }
    val long = maxOf(size.outWidth, size.outHeight)
    if (long <= 0) return null
    val hints = mapOf(com.google.zxing.DecodeHintType.TRY_HARDER to true, com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(com.google.zxing.BarcodeFormat.QR_CODE))
    var last = 0
    for (most in listOf(1400, 3000)) {
        var by = 1
        while (long / by > most) by *= 2
        if (by == last) continue
        last = by
        try {
            val b = ctx.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = by }) } ?: return null
            val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
            val src = com.google.zxing.RGBLuminanceSource(b.width, b.height, px); b.recycle()
            for (x in listOf(src, src.invert())) {   // inverted: a light code on a dark screen
                try { return com.google.zxing.MultiFormatReader().decode(com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(x)), hints).text } catch (_: com.google.zxing.ReaderException) {}
            }
        } catch (e: Exception) { return null } catch (e: OutOfMemoryError) { return null }
    }
    return null
}
