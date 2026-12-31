package labs.vestacore.kohai

import androidx.compose.foundation.selection.toggleable
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.CorporateFare
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.School
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.togetherWith
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

sealed class Screen {
    data object Server : Screen()
    data object Login : Screen()
    data class Main(val tab: String = "home") : Screen()
    data class Post(val id: String) : Screen()
    data object New : Screen()
    /** A screen of its own: practice, settings, about, and the managers' pages (Pages.kt). */
    data class Page(val name: String, val arg: String = "") : Screen()
}

/** What the whole app shares: where it is, and a few counters the bars show. */
class AppState {
    val stack = mutableStateListOf<Screen>()
    var version by mutableIntStateOf(0)      // goes up whenever Repo.D changes, so screens draw again
    /** A tag or a category pressed on a post: the home list opens filtered by it */
    var homeSeed by mutableStateOf<Pair<String, String>?>(null)
    fun showHome(kind: String, v: String) { homeSeed = kind to v; while (stack.size > 1) stack.removeAt(stack.lastIndex); tab("home") }
    var unread by mutableIntStateOf(0)
    var notesEmpty by mutableStateOf(true)  // the bell card is narrower with nothing in it
    var offline by mutableStateOf(false)
    var locked by mutableStateOf(false)
    var cert by mutableStateOf<UnknownCert?>(null)
    /** An editor with changes not saved yet (leaving an edit did not ask): it says whether something
     *  changed; leaving by the back button or the arrow asks first. `leaveAsk` holds the step the person may confirm. */
    var leaveGuard: (() -> Boolean)? = null
    var leaveAsk by mutableStateOf<(() -> Unit)?>(null)
    /** A notification opened in a window of its own: a message to the admins, a security event (NoteDetail, Screens.kt). */
    var noteDetail by mutableStateOf<org.json.JSONObject?>(null)
    var certRetry: (() -> Unit)? = null
    val snack = SnackbarHostState()
    var scan: (() -> Unit)? = null
    /** The same code from a picture in the gallery (someone sent it as a screenshot). */
    var scanImage: (() -> Unit)? = null
    var askNotify: (() -> Unit)? = null
    var serverLocked by mutableStateOf(false)
    /** A user name and first password from a sign-in QR (kohai://setup?...&u=&p=), used once by the sign-in screen. */
    var quickLogin by mutableStateOf<Pair<String, String>?>(null)
    /** A setup link that would move this phone to another server: asked first (a link on any page could otherwise
     *  move the app to a look-alike server, where the person types their password). */
    var switchTo by mutableStateOf<android.net.Uri?>(null)
    /** The question of linking the two accounts: before leaving for the public network, and after signing in there (Twin). */
    var linkStart by mutableStateOf(false)
    var linkAsk by mutableStateOf(false)
    /** A one-time sign-in token from the site's "Open in the app" (kohai://setup?...&t=), used once by the sign-in screen. */
    var handoff by mutableStateOf<String?>(null)
    var applyLink: ((android.net.Uri) -> Unit)? = null
    // the look and light or dark: the account's, as on the site (kept on the phone for the screens before signing in)
    var theme by mutableStateOf(Prefs(KohaiApp.ctx).theme)
    var look by mutableStateOf(Prefs(KohaiApp.ctx).look)

    /* The side menu's state and the scope that moves it live here, not inside the main frame. The frame is drawn under a
       saved-state key that includes the tab (for the scroll place), so a menu choice replaced the frame: the closing
       animation was cancelled with the old frame, and coming back to a page restored the menu as it was saved, open
      . */
    val drawer = androidx.compose.material3.DrawerState(androidx.compose.material3.DrawerValue.Closed)
    // the root's scope (set by KohaiRoot): it carries the frame clock that animations need, and it outlives the frame
    var ui: kotlinx.coroutines.CoroutineScope? = null
    // a page chosen in the side menu changes without a fade: the menu covers it, and the menu sliding away is the motion
    var instantTab = false
    fun closeMenu(animate: Boolean = true) {
        if (drawer.currentValue == androidx.compose.material3.DrawerValue.Closed && drawer.targetValue == androidx.compose.material3.DrawerValue.Closed) return
        ui?.launch { if (animate) drawer.close() else drawer.snapTo(androidx.compose.material3.DrawerValue.Closed) }
    }

    val top get() = stack.lastOrNull() ?: Screen.Server
    fun go(s: Screen) { closeMenu(false); stack.add(s) }
    fun reset(s: Screen) { closeMenu(false); tabHist.clear(); stack.clear(); stack.add(s) }
    /** A tab of the main frame, or a menu page in it ("p:learn"): replaces the top, as the bottom bar does. */
    fun tab(t: String) {
        (stack.lastOrNull() as? Screen.Main)?.tab?.takeIf { it != t }?.let { tabHist.add(it); if (tabHist.size > 30) tabHist.removeAt(0) }
        if (stack.isEmpty()) stack.add(Screen.Main(t)) else stack[stack.size - 1] = Screen.Main(t)
    }
    /* The phone's back key works like the app's back arrow (it closed or jumped to the wrong place):
       a menu page or a tab goes back to the one before it, in order, and only from home does the app close. */
    val tabHist = androidx.compose.runtime.mutableStateListOf<String>()
    fun tabBack(): Boolean {
        val prev = tabHist.removeLastOrNull() ?: return false
        if (stack.isEmpty()) stack.add(Screen.Main(prev)) else stack[stack.size - 1] = Screen.Main(prev)
        return true
    }
    fun back(): Boolean {
        closeMenu(false)
        val g = leaveGuard
        if (stack.size > 1 && g != null && g()) { leaveAsk = { leaveGuard = null; back() }; return true }
        if (stack.size > 1) { stack.removeAt(stack.size - 1); return true }; return false
    }
    /** Leaving after a save: no question. */
    fun backSaved(): Boolean { leaveGuard = null; return back() }
    fun changed() {
        version++
        val u = Repo.meUser()
        val pk = T.picked
        if (u != null && pk != null) { T.picked = null
            if (u.optString("lang") != pk) { T.follow(pk); kotlin.concurrent.thread { runCatching { Repo.setMine("lang", pk) } } }
        } else T.follow(u?.optString("lang"))
        if (u != null) {
            val p = Prefs(KohaiApp.ctx)
            u.optString("theme").takeIf { it in setOf("material", "fluent", "nothing", "liquid") }?.let { look = it; p.look = it }
            u.optString("mode").takeIf { it in setOf("device", "light", "dark") }?.let { theme = it; p.theme = it }
            (a11y(u, "rm") == "on").let { Motion.reduced = it; if (p.still != it) p.still = it }
        }
    }
}

/** Runs a server call off the main thread. An unknown certificate opens the fingerprint dialog. */
suspend fun <R> AppState.io(block: () -> R): Result<R> { val account = Repo.account(); return withContext(Dispatchers.IO) {
    try { Result.success(Repo.within(account, block)) } catch (e: UnknownCert) {
        withContext(Dispatchers.Main) { cert = e }; Result.failure(e)
    } catch (e: Exception) { Result.failure(e) }
} }

/** Reads the state again. 401: back to sign-in. 503 locked: one screen. No network: the cached state, marked. */
suspend fun AppState.sync(): Boolean {
    val account = Repo.account()
    val r = io { Repo.refresh() }
    if (account != Repo.account()) return false  // the person moved to their other account: this answer is not about it
    val res = r.getOrNull()
    offline = r.isFailure
    if (res != null) {
        locked = res.code == 503 && res.json?.optString("error") == "locked"
        if (res.code == 401) { withContext(Dispatchers.IO) { Repo.signOut() }; reset(Screen.Login); return false }
    }
    if (r.isSuccess && res?.ok == true) io { Repo.flush() }.getOrNull()?.takeIf { it > 0 }?.let { io { Repo.refresh() } }
    changed()
    return res?.ok == true
}

@Composable
fun KohaiRoot(st: AppState) {
    st.ui = rememberCoroutineScope()
    val dir = if (T.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    // text size from the account (fs "l": larger), as on the site
    val d = androidx.compose.ui.platform.LocalDensity.current
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val big = when (a11y(Repo.meUser(), "fs")) { "l" -> 1.15f; "xl" -> 1.3f; "xxl" -> 1.5f; else -> 1f }
    CompositionLocalProvider(LocalLayoutDirection provides dir,
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale * big)) {
        BackHandler(enabled = st.stack.size > 1) { st.back() }
        LaunchedEffect(Unit) {
            if (st.stack.isEmpty()) st.reset(if (Net.base.isEmpty()) Screen.Server else if (Repo.signedIn) Screen.Main() else Screen.Login)
            // no sync here: the activity's onResume asks the server on every opening, this one included. Asking here too
            // read everything twice at the start, and each answer drew the whole screen again
        }
        // while the app is open: the notifications every 15 seconds, like the site. The same request tells whether the
        // server is there; with no connection, a small check every 30 seconds instead
        LaunchedEffect(Repo.signedIn, st.version == 0) {
            while (Repo.signedIn) {
                if (Net.online.value) { st.io { Notes.poll(showNew = false) }.getOrNull()?.let { st.unread = it }; delay(15_000) }
                else delay(1_000)  // the no-connection screen counts down and checks by itself
            }
        }
        Box(Modifier.fillMaxSize()) {
            // each screen keeps its scroll place: back from a page returns to the same spot, not the top
            val keep = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
            // a soft change of screens, not a hard cut: the new screen
            // fades in with a small slide from the side it comes from, the old one fades out; about a fifth of a second.
            // With "remove animations" on the phone, Compose follows the phone's animation scale and skips it.
            // the main frame (its bars, its menu) is ONE screen whatever tab or menu page it shows: moving between tabs
            // and menu pages no longer throws the whole frame away and draws it again with the screens' animation, which
            // on a phone looked like a refresh.
            // Only what is inside the frame changes, with a short fade (MainScreen).
            androidx.compose.animation.AnimatedContent(targetState = st.stack.size to st.top, label = "screens",
                contentKey = { (n, top) -> if (top is Screen.Main) "main:$n" else "$n:$top" },
                transitionSpec = {
                    val fwd = targetState.first >= initialState.first
                    val d = if (fwd != T.rtl) 1 else -1
                    (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200, delayMillis = 40)) +
                        androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(240)) { w -> d * w / 14 }) togetherWith
                        (androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)) +
                            androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(240)) { w -> -d * w / 28 })
                }) { (n, top) ->
                keep.SaveableStateProvider(if (top is Screen.Main) "main:$n" else "$n:$top") {
                    when (val s = top) {
                        Screen.Server -> ServerScreen(st)
                        Screen.Login -> LoginScreen(st)
                        is Screen.Main -> MainScreen(st, s.tab)
                        is Screen.Post -> PostScreen(st, s.id)
                        Screen.New -> NewPostScreen(st)
                        is Screen.Page -> PageScreen(st, s)
                    }
                }
            }
            if (Repo.signedIn && !Net.online.value && st.top !is Screen.Server && st.top !is Screen.Login) Offline(st)
            st.switchTo?.let { u ->
                // a setup link names its server in "s"; any other link is the server itself
                val to = (if (u.host == "setup") u.getQueryParameter("s").orEmpty() else (u.host.orEmpty() + if (u.port > 0) ":${u.port}" else "")).removePrefix("https://")
                val first = Net.base.isEmpty()
                AlertDialog(onDismissRequest = { st.switchTo = null },
                    title = { Text(T[if (first) "switch.newT" else "switch.t"]) },
                    text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(T["switch.p"])
                        Text(to, style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr))
                        Text(if (first) T["switch.newP"] else T["switch.from", "x" to Net.base.removePrefix("https://")], style = MaterialTheme.typography.bodySmall)
                    } },
                    confirmButton = { TextButton({ st.switchTo = null; st.applyLink?.invoke(u) }) { Text(T["switch.go"]) } },
                    dismissButton = { TextButton({ st.switchTo = null }) { Text(T["cancel"]) } })
            }
            LinkQuestions(st)
            st.noteDetail?.let { n -> NoteDetail(st, n) }
            st.leaveAsk?.let { go ->
                AlertDialog(onDismissRequest = { st.leaveAsk = null },
                    title = { Text(T["leave.t"]) }, text = { Text(T["leave.p"]) },
                    confirmButton = { TextButton({ st.leaveAsk = null; go() }) { Text(T["leave.go"]) } },
                    dismissButton = { TextButton({ st.leaveAsk = null }) { Text(T["leave.stay"]) } })
            }
            st.cert?.let { c ->
                AlertDialog(onDismissRequest = { st.cert = null },
                    title = { Text(T["cert.title"]) },
                    text = { Column { Text(if (c.names.isEmpty()) T["cert.lead", "h" to c.host] else T["cert.leadName", "h" to c.host, "n" to c.names.joinToString(", ")]); Spacer(Modifier.height(8.dp))
                        Text(c.sha256, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr)) } },
                    confirmButton = { TextButton({ Net.accept(c.host, c.sha256); st.cert = null; st.certRetry?.invoke() }) { Text(T["cert.go"]) } },
                    dismissButton = { TextButton({ st.cert = null }) { Text(T["cert.no"]) } })
            }
        }
    }
}

// ------------------------------------------------------------ connecting

fun normalizeServer(s: String): String? {
    var x = s.trim().trimEnd('/')
    if (x.isEmpty()) return null
    if (!x.startsWith("https://") && !x.startsWith("http://")) x = "https://$x"
    val u = try { Uri.parse(x) } catch (e: Exception) { return null }
    if (u.host.isNullOrEmpty() || u.scheme != "https") return null
    return "https://" + u.host + (if (u.port > 0) ":${u.port}" else "")
}

@Composable
fun ServerScreen(st: AppState) {
    var addr by remember { mutableStateOf(Net.base.removePrefix("https://")) }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val found = rememberFound()
    fun connect(s: String, fp: String? = null, fromMail: Boolean = false, typed: Boolean = false) {
        // back to the organization that waits on this phone: its sign-in is still there
        if (Twin.isServer(s)) { (st.ui ?: scope).launch { st.goOrg() }; return }
        busy = true; err = ""
        // after the certificate question the same connection is tried again: a server found on the network has no
        // typed address, and the retry used to read the empty field
        st.certRetry = { connect(s, fp, fromMail, typed) }
        scope.launch {
            if (fp != null) withContext(Dispatchers.IO) { Connect.use(s, fp) }
            val r = st.io { Net.get("/api/kind", server = s) }
            busy = false
            r.onSuccess { res ->
                if (res.ok && res.json?.has("kind") == true) {
                    withContext(Dispatchers.IO) { Connect.use(s, null, typed) }
                    st.reset(Screen.Login)
                } else if (fromMail) err = T["srv.mailNone"]
                else err = T["srv.notKohai"]
            }.onFailure { e ->
                if (e is WrongName) {
                    // the certificate is for a name, not for this address: connect with the name, the way the site opens
                    val name = e.names.firstOrNull { n -> n.any { ch -> ch.isLetter() } && !n.equals(e.host, ignoreCase = true) }
                    busy = true
                    val hit = name?.let { n -> withContext(Dispatchers.IO) { listOf("https://$n", "https://$n:8443", "https://$n:8453").firstOrNull { Net.isKohai(it) } } }
                    busy = false
                    if (hit != null) connect(hit, typed = typed)
                    // the backup (no Kohai at the certificate's name, so the person may still connect to
                    // this address after comparing the fingerprint, as with an unknown certificate; the pin then stands
                    // for the name check on this address only
                    else if (e.sha256.isNotEmpty()) st.cert = UnknownCert(authority(Uri.parse(s)), e.sha256, e.names)
                    else err = T["srv.certName", "h" to e.host, "n" to e.names.joinToString(", ").ifEmpty { "?" }]
                } else if (e !is UnknownCert) err = if (fromMail) T["srv.mailNone"] else T["srv.off"] + " (" + (e.message ?: e.javaClass.simpleName).take(80) + ")"
            }
        }
    }
    fun go() {
        st.certRetry = { go() }
        val mail = Connect.fromEmail(addr)
        if (mail != null) {
            // the work email: kohai.<the email's domain>, on Kohai's 8443 first, then 443
            busy = true; err = ""
            scope.launch {
                val hit = withContext(Dispatchers.IO) { listOf("$mail:8443", "$mail:8453", mail).firstOrNull { Net.isKohai(it) } }
                busy = false
                if (hit == null) err = T["srv.mailNone"] else connect(hit, fromMail = true)
            }
            return
        }
        val s = normalizeServer(addr) ?: run { err = T["srv.bad"]; return }
        // first: is there Kohai at all? Without a port, Kohai's own 8443 is tried before 443. An address with no Kohai
        // behind it ends here, before any certificate question
        // and the public network's 8453
        val tries = if (Uri.parse(s).port > 0) listOf(s) else listOf("$s:8443", "$s:8453", s)
        busy = true; err = ""
        scope.launch {
            val hit = withContext(Dispatchers.IO) { tries.firstOrNull { Net.isKohai(it) } }
            busy = false
            if (hit == null) err = T["srv.notKohaiPort"] else connect(hit, typed = true)
        }
    }
    Gate {
        Text(T["srv.title"], style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(T["srv.lead"], color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        KButton({ st.scan?.invoke() }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Outlined.QrCodeScanner, null); Spacer(Modifier.padding(4.dp)); Text(T["srv.scan"]) }
        if (found.isNotEmpty()) {
            Text(T["srv.found"], style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
            found.forEach { f ->
                // the fingerprint in a network announcement is not trusted by itself: anyone on the network can announce
                // a "Kohai". The certificate question shows it to compare
                Panel(onClick = { if (!busy) connect(f.server) }, pad = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Dns, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.padding(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.server.removePrefix("https://"), style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOf(f.name.takeIf { n -> n.isNotBlank() && !f.server.contains(n, true) }, if (f.kind == "public") T["srv.pub"] else T["srv.org"]).filterNotNull().joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        // a code from a picture in the gallery here too, as on the sign-in screen
        KOutlined({ st.scanImage?.invoke() }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.PhotoLibrary, null); Spacer(Modifier.width(6.dp)); Text(T["login.gallery"]) }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f)); Text("  " + T["srv.or"] + "  ", color = MaterialTheme.colorScheme.onSurfaceVariant); HorizontalDivider(Modifier.weight(1f)) }
        OutlinedTextField(addr, { addr = it; err = "" }, colors = fieldColors(), label = { Text(T["srv.addr"]) }, singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), isError = err.isNotEmpty(),
            supportingText = { if (err.isNotEmpty()) Text(err) }, modifier = Modifier.fillMaxWidth())
        KOutlined({ go() }, enabled = !busy, blank = addr.isBlank(), modifier = Modifier.fillMaxWidth()) { Text(T["srv.go"]) }
    }
}

/** The stacked lockup, centered, as on the site's sign-in page. */
@Composable
fun Brand() = StackedLogo()

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun LoginScreen(st: AppState) {
    var user by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var ticket by remember { mutableStateOf<String?>(null) }
    var keepDevice by remember { mutableStateOf(false) }  // "do not ask for a code on this device for 30 days"
    var sends by remember { mutableIntStateOf(0) }
    var viaApp by remember { mutableStateOf(false) }  // the code comes from an authenticator app, not by email
    var err by remember { mutableStateOf("") }
    var must by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var public by remember { mutableStateOf(false) }
    var orgName by remember { mutableStateOf("") }
    var signup by remember { mutableStateOf(true) }
    var signupPolicy by remember { mutableStateOf(true) }  // false: sign-up waits for the network's policy and terms, not for a mail server
    val ctx = LocalContext.current
    // the app saves the sign-in itself (Creds.save), so the phone's autofill is told not to ask a second time
    val autofill = androidx.compose.ui.platform.LocalAutofillManager.current
    // "typed": the password was typed here, so after signing in the phone offers to save it (not one from a QR or a
    // saved password, which is already kept)
    var typed by remember { mutableStateOf(false) }
    LaunchedEffect(Net.base, T.lang) {
        // the organization's name: kept from the last answer of this server, so it shows at once, and asked again a few
        // times when the answer does not come (the box with the name was missing)
        val pr = Prefs(KohaiApp.ctx)
        val kept = pr.orgOf(Net.base)
        if (kept.isNotEmpty()) orgName = kept
        for (i in 0 until 24) {  // about two minutes: a slow first answer (a VPN, mobile data) still brings the name
            val j = st.io { Net.get("/api/kind") }.getOrNull()?.json
            if (j != null && j.has("kind")) {
                public = j.optString("kind") == "public"
                signup = j.optBoolean("signup", true); signupPolicy = j.optBoolean("signupPolicy", true)
                orgName = j.optJSONObject("org")?.let { it.optString(T.lang).ifEmpty { it.optString("en").ifEmpty { it.optString("he") } } }.orEmpty()
                pr.setOrgOf(Net.base, orgName)
                break
            }
            kotlinx.coroutines.delay(if (i < 3) 1500L * (i + 1) else 5000L)
        }
    }
    fun done() {
        scope.launch {
            val w = st.io { Net.get("/api/me") }.getOrNull()
            // no session after all: stay on the sign-in screen and say so, never an empty app
            if (w?.ok != true || w.json?.optString("me").isNullOrEmpty()) { err = if (w == null) T["srv.off"] else loginErr(w); busy = false; return@launch }
            // a first password that must be changed is not offered for saving (it stops working in a moment)
            if (w?.json?.optBoolean("mustChange") == true) { must = true; typed = false; busy = false; return@launch }
            // the app offers to save the sign-in itself; when the phone cannot show that sheet, its autofill service offers it
            if (typed && user.isNotBlank() && pw.isNotEmpty()) { typed = false; if (Creds.save(ctx, user.trim(), pw)) autofill?.cancel() else autofill?.commit() }
            else autofill?.cancel()
            st.io { Repo.signOut(); Repo.setMe(w?.json?.optString("me") ?: "", w?.json?.optString("kind") ?: "org") }
            st.sync(); busy = false
            st.reset(Screen.Main()); st.afterSignIn()
            st.io { Notes.poll(showNew = false) }  // what is already there is not shown again as new
        }
    }
    fun login(fromKeys: Boolean = false) {
        if (user.isBlank() || pw.isEmpty()) { err = T["login.bad"]; return }
        typed = fromKeys
        busy = true; err = ""
        scope.launch {
            val r = st.io { Net.post("/api/auth/login", JSONObject().put("username", user.trim()).put("password", pw).put("remember", true)) }.getOrNull()
            when {
                r == null -> { err = T["srv.off"]; busy = false }
                // the server answers a sign-in that needs a code with 200 and {"ok": false, "mfa": true}: the code comes
                // first (the app skipped the code and opened an empty app without a session)
                r.json?.optBoolean("mfa") == true -> { ticket = r.json.optString("ticket"); viaApp = r.json.optString("via") == "app"
                    // the code screen in the account's language (it was in English)
                    r.json.optString("lang").takeIf { (it == "he" || it == "en") && T.picked == null }?.let { T.follow(it) }; busy = false }
                r.ok && r.json?.optBoolean("ok") == true -> done()
                else -> { err = loginErr(r); busy = false }
            }
        }
    }
    // the email with the code: when the mail server refuses it, the screen says so instead of leaving the person to wait
    // for nothing (the site's mfaWatch)
    LaunchedEffect(ticket, sends) {
        val tk = ticket ?: return@LaunchedEffect
        if (viaApp) return@LaunchedEffect
        kotlinx.coroutines.delay(1500)
        repeat(13) {
            when (st.io { Net.post("/api/auth/mfa/state", JSONObject().put("ticket", tk)) }.getOrNull()?.json?.optString("state")) {
                "failed" -> { err = T["s.mfa.noSend"]; return@LaunchedEffect }
                "sent" -> return@LaunchedEffect
            }
            kotlinx.coroutines.delay(2500)
        }
    }
    fun mfa() {
        busy = true; err = ""
        scope.launch {
            val r = st.io { Net.post("/api/auth/mfa", JSONObject().put("ticket", ticket).put("code", code.trim()).put("keep", true).put("remember", keepDevice)) }.getOrNull()
            if (r?.ok == true) done() else { err = if (r == null) T["srv.off"] else loginErr(r); busy = false }
        }
    }
    // a sign-in QR: the details fill in and sign in at once (the first password is replaced right after)
    LaunchedEffect(st.quickLogin) { st.quickLogin?.let { (u, p) -> st.quickLogin = null; user = u; pw = p; login() } }
    var askedSaved by remember { mutableStateOf(false) }
    // a saved password, offered by the phone as in other apps; picking one signs in at once
    LaunchedEffect(Net.base) {
        if (st.quickLogin != null || st.handoff != null) return@LaunchedEffect
        askedSaved = true
        Creds.pick(ctx)?.let { (u, p) -> if (ticket == null && !busy) { user = u; pw = p; login() } }
    }
    // "Open in the app" on the site: the browser was signed in, so the app is too (a token for one use, 2 minutes)
    LaunchedEffect(st.handoff) {
        val tk = st.handoff ?: return@LaunchedEffect
        st.handoff = null; busy = true; err = ""
        val r = st.io { Net.post("/api/auth/handoff", JSONObject().put("t", tk)) }.getOrNull()
        if (r?.ok == true) done() else { busy = false; err = if (r == null) T["srv.off"] else loginErr(r) }
    }
    Gate {
        Text(if (ticket == null) T["login.title"] else T["mfa.title"], style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        // the organization's name with the server's address under it, not the address alone
        // as the site's sign-in box (.lg-org): a tinted box with the building mark, "Signing in to" and the name; the address under it
        // the box is always drawn (the address alone, as a bare line, "not designed right"): with the
        // organization's name once it is known, and with the address as its main line until then
        run {
            val lk = LocalLook.current; val shape = RoundedCornerShape(12.dp)
            Row(Modifier.fillMaxWidth().clip(shape).background(lk.primary.copy(alpha = .10f)).border(1.dp, lk.primary.copy(alpha = .24f), shape).padding(vertical = 10.dp, horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(if (public) Icons.Outlined.Public else Icons.Outlined.CorporateFare, null, tint = lk.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(T["s.lg.orgT"], style = MaterialTheme.typography.labelMedium, color = lk.muted)
                    val addr = Net.base.removePrefix("https://")
                    if (orgName.isNotEmpty()) {
                        Text(orgName, style = MaterialTheme.typography.titleMedium.copy(textDirection = Auto, fontWeight = FontWeight.Bold), color = lk.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        // on the sign-in screen the address is always shown, the name or IP the phone connects to; inside the system it stays for whoever typed it and for administrators
                        Text(addr, color = lk.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr))
                    } else Text(addr, style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr, fontWeight = FontWeight.Bold),
                        color = lk.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (must) {
            // the new password is chosen here, not on the site
            // the new password is the one offered for saving
            NewPasswordForm(st) { npw -> must = false; busy = true; autofill?.cancel(); if (user.isNotBlank()) (st.ui ?: scope).launch { Creds.save(ctx, user.trim(), npw) }; done() }
        } else if (ticket == null) {
            // a tap on the empty name field offers the saved accounts again, as in other apps (the
            // phone's own sheet (Google Password Manager, or whichever service the phone is set to); once per screen
            OutlinedTextField(user, { user = it }, colors = fieldColors(), label = { Text(T[if (public) "login.userPub" else "login.user"]) }, singleLine = true,
                modifier = Modifier.fillMaxWidth().fillAs(androidx.compose.ui.autofill.ContentType.Username, androidx.compose.ui.autofill.ContentType.EmailAddress).onFocusChanged { f ->
                    if (f.isFocused && user.isBlank() && !askedSaved && !busy) { askedSaved = true
                        scope.launch { Creds.pick(ctx)?.let { (u, p) -> if (ticket == null && !busy) { user = u; pw = p; login() } } } }
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
            OutlinedTextField(pw, { pw = it }, colors = fieldColors(), label = { Text(T["login.pw"]) }, singleLine = true, modifier = Modifier.fillMaxWidth().fillAs(androidx.compose.ui.autofill.ContentType.Password),
                visualTransformation = PasswordVisualTransformation(), textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                isError = err.isNotEmpty(), supportingText = { if (err.isNotEmpty()) Text(err) })
            KButton({ login(fromKeys = true) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(T["login.go"]) }
            // a sign-in QR from the one who made the account (when the organization turned it on)
            KOutlined({ st.scan?.invoke() }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.QrCodeScanner, null); Spacer(Modifier.width(6.dp)); Text(T["login.scan"]) }
            // the same code from a picture: it often arrives as a screenshot on this very phone, which its camera cannot scan
            KOutlined({ st.scanImage?.invoke() }, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.PhotoLibrary, null); Spacer(Modifier.width(6.dp)); Text(T["login.gallery"]) }
            // the links in one centered row (one on the right and one centered under it looked odd)
            androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                // the public network was opened from an organization that waits on this phone
                if (Twin.org != null) TextButton({ (st.ui ?: scope).launch { st.goOrg() } }) { Text(T["s.pn.backOrg"]) }
                if (!st.serverLocked) TextButton({ st.reset(Screen.Server) }) { Text(T["login.other"]) }
                // signing up exists only in a public network, and happens in the app
                // no mail server on the network: the code could not arrive, so no sign-up
                if (public && signup) TextButton({ st.go(Screen.Page("register")) }) { Text(T["s.pn.regLink"]) }
                // the privacy notice before signing in, as under the site's sign-in (who is responsible, whom to ask)
                TextButton({ st.go(Screen.Page("privacy")) }) { Text(T["login.privacy"]) }
            }
            if (public && !signup) Text(T[if (signupPolicy) "s.pn.regOff" else "s.pn.regPolicy"], style = MaterialTheme.typography.bodySmall, color = LocalLook.current.muted,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
        } else {
            Text(if (viaApp) T["mfa.leadApp"] else T["mfa.lead"])
            OutlinedTextField(code, { code = it.filter { c -> c.isDigit() }.take(6) }, colors = fieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), isError = err.isNotEmpty(),
                supportingText = { if (err.isNotEmpty()) Text(err) })
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).toggleable(keepDevice, role = androidx.compose.ui.semantics.Role.Checkbox) { keepDevice = it }, verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(keepDevice, null, Modifier.padding(12.dp))
                Text(T["s.mfa.remember"], style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
            KButton({ mfa() }, enabled = !busy && code.length == 6, modifier = Modifier.fillMaxWidth()) { Text(T["mfa.go"]) }
            if (!viaApp) TextButton({ err = ""; scope.launch { st.io { Net.post("/api/auth/mfa/resend", JSONObject().put("ticket", ticket)) }; sends++ } }) { Text(T["mfa.again"]) }
        }
    }
}

private fun loginErr(r: Res): String {
    val k = r.json?.optJSONObject("error")?.optString("key") ?: r.json?.optString("error") ?: ""
    return when (k) {
        "srv.loginBad", "" -> T["login.bad"]
        else -> if (r.code == 429) T["login.slow"] else T.words(k)
    }
}

/** Registers an editor's "changed?" check while it is on the screen. */
@Composable
fun LeaveGuard(st: AppState, changed: () -> Boolean) {
    val now = androidx.compose.runtime.rememberUpdatedState(changed)
    androidx.compose.runtime.DisposableEffect(Unit) {
        val g: () -> Boolean = { now.value() }
        st.leaveGuard = g
        onDispose { if (st.leaveGuard === g) st.leaveGuard = null }
    }
}

@Composable
fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

/** Sign-in and connecting: the lockup, a panel with the form, and "by Vesta Core Labs" under it, like the site. */
@Composable
fun Gate(content: @Composable () -> Unit) {
    // the whole sign-in fits on the screen with no scrolling (on a phone of ordinary height
    // (under 900dp, after the bars) or with a larger font, the lockup is smaller and the gaps tighter. Scrolling stays
    // only as a last resort on a very small screen.
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        val fs = androidx.compose.ui.platform.LocalDensity.current.fontScale
        val short = maxHeight < 900.dp || fs > 1.1f
        // the full logo whenever the phone has the height for it; smaller only on a really short screen or a large font
        //
        val logo = if (maxHeight >= 740.dp && fs <= 1.1f) 150.dp else minOf(120.dp, maxHeight * 0.16f)
        Column(Modifier.widthIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(if (short) 8.dp else 14.dp)) {
            // the language, before signing in too, as on the site (a tap turns the whole app around
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                val other = if (T.lang == "he") "en" else "he"
                TextButton({ T.follow(other); T.picked = other }) {
                    Icon(Icons.Outlined.Language, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(if (other == "he") "עברית" else "English")
                }
            }
            StackedLogo(logo)
            Panel(pad = androidx.compose.foundation.layout.PaddingValues(if (short) 14.dp else 18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(if (short) 8.dp else 12.dp)) { content() }
            }
        }
    }
}

// ------------------------------------------------------------ the main screen with its tabs

@Composable
fun MainScreen(st: AppState, tab: String) {
    @Suppress("UNUSED_VARIABLE") val ver = st.version
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawer = st.drawer
    // onboarding is always in the bottom bar, as on the site (the public network has none
    val showOnb = !Repo.isPublic
    // the bottom bar: what is used every day. The rest of the site's menu is in the drawer.
    val tabs = buildList {
        add(Triple("home", Icons.Outlined.Home, Icons.Filled.Home))
        if (showOnb) add(Triple("onb", Icons.Outlined.School, Icons.Filled.School))
        add(Triple("saved", Icons.Outlined.Bookmarks, Icons.Filled.Bookmarks))
        add(Triple("me", Icons.Outlined.Person, Icons.Filled.Person))
    }
    /* From the side menu: the page changes at once under the open menu, and the menu slides away over the new page only
       after the new page is drawn. Before, the new page was composed in the same frame the menu started to close, the
       frames froze, the menu vanished at once and the old page showed for a moment and faded (a screen recording from
       testing: "a flicker between the tap and the screen coming up"). */
    fun tabGo(t: String) {
        if (!drawer.isOpen) { st.tab(t); return }
        st.instantTab = true; st.tab(t)
        // one frame for the new page, then a short close (the page is there and
        // the menu waits, then closes slowly; about 2 frames and 170 ms before, now 1 frame and 140 ms)
        st.ui?.launch {
            androidx.compose.runtime.withFrameNanos { }; st.instantTab = false
            @Suppress("DEPRECATION")
            try { drawer.animateTo(androidx.compose.material3.DrawerValue.Closed, androidx.compose.animation.core.tween(140, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { st.closeMenu() }
        }
    }
    // a menu page opens in this same frame, with the same bars, like the tabs (one design for all)
    fun page(name: String) = tabGo("p:$name")
    val pageName = tab.removePrefix("p:").takeIf { tab.startsWith("p:") }
    var bell by remember { mutableStateOf(false) }
    var find by remember { mutableStateOf(false) }
    BackHandler(enabled = (tab != "home" || st.tabHist.isNotEmpty()) && st.stack.size == 1) { st.closeMenu(false); if (!st.tabBack()) st.tab("home").also { st.tabHist.clear() } }
    BackHandler(enabled = drawer.isOpen) { st.closeMenu() }
    // the last back press asks before the app closes
    var askExit by remember { mutableStateOf(false) }
    BackHandler(enabled = tab == "home" && st.tabHist.isEmpty() && st.stack.size == 1 && !drawer.isOpen) { askExit = true }
    if (askExit) {
        val act = LocalContext.current as? android.app.Activity
        AlertDialog(onDismissRequest = { askExit = false }, containerColor = k.solid,
            title = { Text(T["exit.t"], color = k.text) },
            confirmButton = { TextButton({ askExit = false; act?.finish() }) { Text(T["exit.yes"]) } },
            dismissButton = { TextButton({ askExit = false }) { Text(T["cancel"]) } })
    }
    val org = if (Repo.isPublic) T["public"] else Repo.orgName(T.lang)
    Box(Modifier.fillMaxSize()) {
    // the drawer opens from the menu button only: a swipe inside a page (the mail preview, a sideways row) opened it by accident
    ModalNavigationDrawer(drawerState = drawer, gesturesEnabled = drawer.isOpen, drawerContent = {
        ModalDrawerSheet(drawerContainerColor = k.solid, drawerShape = RoundedCornerShape(topEnd = k.r, bottomEnd = k.r),
            // a fixed width: the sheet took the width of its longest line, so when the chosen item turned bold the drawer
            // grew, its closed position moved, and that cut off the closing animation
            modifier = Modifier.fillMaxWidth(.84f).widthIn(max = 310.dp)) {
            Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 16.dp)) {
                Box(Modifier.padding(start = 8.dp, bottom = 6.dp)) { HeaderBrand(org) }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                @Composable fun Item(label: String, icon: ImageVector, on: Boolean = false, outside: Boolean = false, badge: Int = 0, go: () -> Unit) =
                    NavigationDrawerItem(label = { Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)) },
                        selected = on, onClick = go, icon = { Icon(icon, null) }, shape = RoundedCornerShape(k.rs.coerceAtLeast(12.dp)),
                        badge = { if (badge > 0) Badge { Text("$badge") } else if (outside) Icon(Icons.AutoMirrored.Outlined.OpenInNew, T["onSite"], Modifier.size(16.dp), tint = k.muted) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = if (k.inkOn) k.text else k.tonal, selectedTextColor = if (k.inkOn) k.bg else k.onTonal,
                            selectedIconColor = if (k.inkOn) k.bg else k.onTonal, unselectedContainerColor = Color.Transparent,
                            unselectedTextColor = k.text, unselectedIconColor = k.muted),
                        modifier = Modifier.height(44.dp)) // 44: the smallest touch target
                // a small title over every group, like "Management", and tighter rows, so the whole menu fits without
                // scrolling (the first group has no line above it
                @Composable fun Group(title: String, first: Boolean = false) {
                    if (!first) HorizontalDivider(Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp), color = k.line)
                    Text(title, style = MaterialTheme.typography.labelMedium, color = k.muted, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp))
                }
                // only what the bottom bar does not have: no button twice
                if (!Repo.isPublic) { Group(T["side.gLearn"], first = true); Item(T["side.learn"], Icons.Outlined.Quiz, pageName == "learn") { page("learn") } }
                if (!Repo.isPublic && Repo.manages()) {
                    Group(T["side.admin"])
                    Item(T["side.overview"], Icons.Outlined.SpaceDashboard, pageName == "overview") { page("overview") }
                    Item(T["side.people"], Icons.Outlined.Group, pageName == "people") { page("people") }
                    Item(T["side.units"], Icons.Outlined.AccountTree, pageName == "units") { page("units") }
                    if (Repo.isAdmin()) Item(T["side.mails"], Icons.Outlined.Mail, pageName == "mails") { page("mails") }
                    if (Repo.isAdmin()) Item(T["side.log"], Icons.Outlined.History, pageName == "log") { page("log") }
                    if (canPacks()) Item(T["s.pk.t"], Icons.Outlined.Inventory2, pageName == "packs") { page("packs") }
                    if (Repo.isAdmin()) Item(T["side.settings"], Icons.Outlined.Settings, pageName == "settings") { page("settings") }
                    Item(T["side.qr"], Icons.Outlined.QrCode2, pageName == "qr") { page("qr") }
                }
                // the public network: its fields open the home
                // list filtered by them, and its admins reach the same pages as on the site
                if (Repo.isPublic) {
                    var allFields by remember { mutableStateOf(false) }
                    val fields = Repo.fields()
                    if (fields.isNotEmpty()) {
                        Group(T["side.gFields"], first = true)
                        // with many fields the menu shows the 6 with the most posts, and "All fields" opens the rest in place
                        //, as the site
                        val counts = Repo.posts().groupingBy { it.optString("field") }.eachCount()
                        val shown = if (allFields || fields.size <= 7) fields else fields.sortedByDescending { counts[it.optString("id")] ?: 0 }.take(6)
                        shown.forEach { f -> Item(Repo.name(f, T.lang), catIcon(f.optString("icon").ifEmpty { f.optString("i") })) { st.closeMenu(); st.showHome("cat", f.optString("id")) } }
                        if (fields.size > 7) Item(if (allFields) T["s.r38.fewF"] else T["s.r38.allF", "n" to fields.size],
                            if (allFields) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore) { allFields = !allFields }
                    }
                    if (Repo.isAdmin()) {
                        Group(T["side.admin"], first = fields.isEmpty())
                        Item(T["side.people"], Icons.Outlined.Group, pageName == "people") { page("people") }
                        Item(T["side.log"], Icons.Outlined.History, pageName == "log") { page("log") }
                        Item(T["side.settings"], Icons.Outlined.Settings, pageName == "settings") { page("settings") }
                    }
                }
                Group(T["side.gMe"], first = Repo.isPublic && Repo.fields().isEmpty() && !Repo.isAdmin())
                Item(T["side.mine"], Icons.Outlined.Tune, pageName == "mine") { page("mine") }
                Item(T["side.about"], Icons.Outlined.Info, pageName == "about") { page("about") }
                // the person's other account, as the "Public" and "Organization" buttons at the top of the site
                if (Twin.offered(st)) Item(T["s.acc.toPub"], Icons.Outlined.Public) { st.closeMenu(); if (Repo.meUser()?.optJSONObject("pub") == null) st.linkStart = true else (st.ui ?: scope).launch { st.goPublic(link = false) } }
                if (Twin.org != null) Item(T["s.pn.backOrg"], Icons.Outlined.CorporateFare) { st.closeMenu(); (st.ui ?: scope).launch { st.goOrg() } }
                // signing out sits at the bottom of the menu, as on the site, in the same group
                Item(T["me.out"], Icons.AutoMirrored.Outlined.Logout) {
                    st.closeMenu(); scope.launch { st.io { Net.post("/api/auth/logout"); if (!Repo.isPublic) Twin.forget(); Net.leaveSession(); Repo.signOut() }; st.reset(Screen.Login) } }
                }
            }
        }
    }) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { KSnackHost(st.snack) },
            topBar = {
                Row(Modifier.fillMaxWidth().barBlend(k, top = true).padding(start = 4.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ st.ui?.launch { drawer.open() } }) { Icon(Icons.Outlined.Menu, T["menu"], tint = k.text) }
                    Box(Modifier.tourTarget("brand")) { HeaderBrand(org) }
                    Spacer(Modifier.weight(1f))
                    // the global search, right next to the bell, in a card of the bell's style (Find.kt)
                    Box {
                        IconButton({ find = !find; bell = false }, Modifier.tourTarget("search")) { Icon(Icons.Outlined.Search, T["s.gs.open"], tint = k.text) }
                        val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 6.dp.roundToPx() }
                        if (find) androidx.compose.ui.window.Popup(popupPositionProvider = remember(gap) { object : androidx.compose.ui.window.PopupPositionProvider {
                                override fun calculatePosition(anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize,
                                    layoutDirection: LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize) =
                                    androidx.compose.ui.unit.IntOffset(((windowSize.width - popupContentSize.width) / 2).coerceAtLeast(0), anchorBounds.bottom + gap)
                            } },
                            onDismissRequest = { find = false }, properties = androidx.compose.ui.window.PopupProperties(focusable = true)) {
                            CompositionLocalProvider(LocalLayoutDirection provides if (T.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                FindFrame { FindCard(st, tabs.map { it.first to it.second }, { page(it) }, { tabGo(it) }) { find = false } }
                            }
                        }
                    }
                    // the bell, as on the site and in other apps: a floating card under it, not a whole screen
                    Box {
                        IconButton({ bell = !bell; find = false }) {
                            val ic = if (bell) Icons.Filled.Notifications else Icons.Outlined.Notifications
                            if (st.unread > 0) BadgedBox(badge = { Badge { Text(if (st.unread > 99) "99+" else st.unread.toString()) } }) { Icon(ic, T["notes"], tint = k.text) }
                            else Icon(ic, T["notes"], tint = k.text)
                        }
                        // in the middle of the screen, under the top bar
                        val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 6.dp.roundToPx() }
                        if (bell) androidx.compose.ui.window.Popup(popupPositionProvider = remember(gap) { object : androidx.compose.ui.window.PopupPositionProvider {
                                override fun calculatePosition(anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize,
                                    layoutDirection: LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize) =
                                    androidx.compose.ui.unit.IntOffset(((windowSize.width - popupContentSize.width) / 2).coerceAtLeast(0), anchorBounds.bottom + gap)
                            } },
                            onDismissRequest = { bell = false }, properties = androidx.compose.ui.window.PopupProperties(focusable = true)) {
                            CompositionLocalProvider(LocalLayoutDirection provides if (T.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                // narrower when there is nothing in it
                                Box(Modifier.padding(horizontal = 8.dp).width(if (st.unread == 0 && st.notesEmpty) 200.dp else 256.dp).heightIn(max = 380.dp)
                                    .shadow(8.dp, RoundedCornerShape(k.rs)).clip(RoundedCornerShape(k.rs)).background(k.solid)
                                    .border(1.dp, k.line, RoundedCornerShape(k.rs))) {
                                    NotesTab(st, popup = true) { bell = false }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.tourTarget("avatar").clip(androidx.compose.foundation.shape.CircleShape).clickable { tabGo("me") }) { Avatar(Repo.meUser()?.optString("display") ?: "", 36.dp) }
                }
            },
            floatingActionButton = {
                if (tab == "home" && !st.locked) {
                    if (k.floating) FloatingActionButton({ st.go(Screen.New) }, shape = androidx.compose.foundation.shape.CircleShape,
                        containerColor = k.primary, contentColor = k.onPrimary) { Icon(Icons.Outlined.Edit, T["new"]) }
                    else ExtendedFloatingActionButton(onClick = { st.go(Screen.New) }, shape = RoundedCornerShape(k.rs.coerceAtMost(16.dp)),
                        containerColor = if (k.inkOn) k.text else k.primary, contentColor = if (k.inkOn) k.bg else k.onPrimary,
                        icon = { Icon(Icons.Outlined.Edit, null) }, text = { Text(T["new"], fontWeight = FontWeight.SemiBold) })
                }
            },
            bottomBar = {
                val bar: @Composable () -> Unit = {
                    NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp, windowInsets = WindowInsets(0)) {
                        tabs.forEach { (key, off, on) ->
                            NavigationBarItem(selected = tab == key, onClick = { tabGo(key) }, modifier = Modifier.tourTarget("nav.$key"),
                                icon = {
                                    val ic = if (tab == key) on else off
                                    Icon(ic, null)
                                },
                                label = { Text(T[if (key == "onb") "nav.$key" else key], maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (tab == key) FontWeight.SemiBold else FontWeight.Normal)) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = if (k.inkOn) k.text else k.tonal,
                                    selectedIconColor = if (k.inkOn) k.bg else k.onTonal, selectedTextColor = k.text,
                                    unselectedIconColor = k.muted, unselectedTextColor = k.muted),
                                alwaysShowLabel = true)
                        }
                    }
                }
                if (k.floating) Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(if (k.dark) Color(0xFF16202E) else Color.White)
                        .border(1.dp, k.line, RoundedCornerShape(30.dp))) { bar() }
                } else Box(Modifier.fillMaxWidth().barBlend(k, top = false)) { bar() }
            }) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                // each tab and menu page keeps what it remembers (an open part, a filter) while another one is shown,
                // and the change between them is a short fade inside the frame, not a new frame
                val tabKeep = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                if (st.locked) Centered { Text(T["locked"]); KButton({ scope.launch { st.sync() } }) { Text(T["retry"]) } }
                else androidx.compose.animation.AnimatedContent(targetState = tab, label = "tabs",
                    transitionSpec = { if (st.instantTab) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        else androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160, delayMillis = 30)) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)) }) { tab -> val pageName = tab.removePrefix("p:").takeIf { tab.startsWith("p:") }   // this tab's own page, also while it fades out
                    tabKeep.SaveableStateProvider(tab) { when (tab) {
                    "home" -> HomeTab(st, saved = false)
                    "saved" -> HomeTab(st, saved = true)
                    "onb" -> OnboardingTab(st)
                    "notes" -> NotesTab(st)
                    "me" -> MeTab(st)
                    else -> if (pageName != null) Column(Modifier.fillMaxSize()) {
                        Text(pageTitle(pageName), style = MaterialTheme.typography.headlineSmall, color = k.text,
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        // a gap under the title, and the page scrolls inside its own frame, so a card never looks cut off
                        // at the top (About)
                        Box(Modifier.weight(1f).clipToBounds()) { PageBody(st, pageName) }
                    } else HomeTab(st, saved = false)
                } } }
            }
        }
    }
    // the tour draws over the whole frame, so it can ring the real search box, tabs and buttons
    Tour(st)
    }
}


/** The server's address is shown to whoever typed it, and to system admins; the others see the organization's name.
 *  An address the person did not type tells them nothing they need, and it shows how the network is built. */
fun showServerAddress(): Boolean = Prefs(KohaiApp.ctx).typed || (Repo.signedIn && Repo.isAdmin())


/* No connection to the server (a screen over everything, so nothing is changed that cannot be
   saved. What was on the screen stays under it, typed text included, and comes back with the connection. */
@Composable
internal fun Offline(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var left by remember { mutableIntStateOf(30) }
    fun check() { busy = true; scope.launch { st.io { Net.ping() }; busy = false; left = 30 } }
    // a check every 30 seconds, counted down on the screen
    LaunchedEffect(Unit) { while (true) { delay(1_000); if (!busy) { left--; if (left <= 0) { left = 30; check() } } } }
    // solid, over the bars too, and taking every touch (the page showed through)
    Box(Modifier.fillMaxSize().background(k.bg).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { }
        .systemBarsPadding().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.CloudOff, null, Modifier.size(56.dp), tint = k.muted)
            Text(T["off.t"], style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, textDirection = Auto), color = k.text)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(T["off.p"], style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.muted)
            }
            KButton({ check() }, enabled = !busy) {
                Icon(Icons.Outlined.Refresh, null); Spacer(Modifier.width(6.dp)); Text(T[if (busy) "off.trying" else "off.retry"]) }
            // the public network does not answer: the organization may, and it waits on this phone
            if (Twin.org != null) TextButton({ (st.ui ?: scope).launch { st.goOrg() } }) { Text(T["s.pn.backOrg"]) }
        }
    }
}
