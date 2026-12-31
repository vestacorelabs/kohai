package labs.vestacore.kohai

import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction as clickAction
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Presses everything there is to press, on every screen of the app, against a live server (crawl.sh). One screen is one
 * test: an exception stops that screen and says which press did it. Each press starts from the screen as it opens.
 * What the app said in its message line, and the presses, are written to crawl.txt next to the pictures.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class Crawl(private val spec: String) {
    private fun hasClickAction() = clickAction() and isEnabled()   // a button that is off cannot be pressed by a finger
    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun specs(): List<Array<Any>> = (System.getProperty("shotsOnly") ?: "admin:Main:home").split(",").map { arrayOf<Any>(it) }
        val out = File(File(System.getProperty("shotsDir") ?: "/tmp/kohai-shots/shots").parentFile, "crawl.txt")
    }
    @get:Rule val rule = createComposeRule()

    private fun label(n: SemanticsNode): String {
        val s = ArrayList<String>()
        fun walk(x: SemanticsNode) {
            x.config.getOrNull(SemanticsProperties.Text)?.forEach { s.add(it.text) }
            x.config.getOrNull(SemanticsProperties.ContentDescription)?.forEach { s.add(it) }
            x.children.forEach(::walk)
        }
        walk(n); return s.joinToString(" ").replace("\n", " ").take(60)
    }

    @Test fun crawl() {
        val p = spec.split(":"); val user = p[0]
        fun signIn() {
            Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
            val r = Net.post("/api/auth/login", JSONObject().put("username", user).put("password", FlowEnv.pw).put("remember", true))
            check(r.code == 200 && r.json?.optBoolean("mfa") != true) { "sign-in failed ${r.code} ${r.json}" }
            Repo.init(KohaiApp.ctx); Repo.signOut(); Repo.refresh()
        }
        // every test has a data folder of its own, and FileProvider keeps the one of the test before
        androidx.core.content.FileProvider::class.java.declaredFields.filter { java.util.HashMap::class.java.isAssignableFrom(it.type) }
            .forEach { it.isAccessible = true; (it.get(null) as? MutableMap<*, *>)?.clear() }
        signIn()
        T.lang = System.getProperty("shotsLang") ?: "en"
        val s: Screen = when (p[1]) { "Main" -> Screen.Main(p.drop(2).joinToString(":").ifEmpty { "home" }); "Post" -> Screen.Post(p[2]); "New" -> Screen.New
            else -> Screen.Page(p[2], p.drop(3).joinToString(":")) }
        val threads = ArrayList<String>(); val was = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e -> threads.add("${t.name}: $e at ${e.stackTrace.firstOrNull { it.className.contains("kohai") }}") }
        var turn by mutableIntStateOf(0)
        var st = AppState()
        rule.setContent { key(turn) { KohaiTheme("material", "light") { KohaiRoot(st) } } }
        fun settle(ms: Long = 350) { rule.waitForIdle(); rule.mainClock.advanceTimeBy(ms); rule.waitForIdle() }
        fun open() {
            if (!Repo.signedIn) signIn()
            rule.runOnUiThread { st = AppState().also { it.reset(s) }; turn++ }
            settle(); Thread.sleep(60); settle()
        }
        val said = LinkedHashSet<String>(); var last = "opening"; var done = 0; var total = 0
        val skip = listOf(T["s.logout"], T["logout"], "Sign out", "Delete my account", "Delete account", "התנתקות", "מחיקת החשבון")
        // Robolectric never comes to rest while a window with a text field is open, also with a bare Material dialog and
        // none of the app's code. Such a window is counted as opened, and the screen is drawn again.
        androidx.test.espresso.IdlingPolicies.setMasterPolicyTimeout(4, java.util.concurrent.TimeUnit.SECONDS)
        var windows = 0
        try {
            open()
            total = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            var i = 0
            while (i < rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().size && i < 140) {
                val name = label(rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()[i])
                last = "[$i] $name"
                if (skip.none { it.length > 3 && name.contains(it) }) {
                    rule.onAllNodes(hasClickAction())[i].performSemanticsAction(SemanticsActions.OnClick)
                    try { settle(); Thread.sleep(50); settle() } catch (e: androidx.test.espresso.AppNotIdleException) {
                        windows++; said.add("$name -> a window with a field"); st = AppState().also { it.reset(s) }; turn++
                    }
                    st.snack.currentSnackbarData?.visuals?.message?.let { said.add("$name -> $it") }
                    done++
                    open()
                }
                i++
            }
        } catch (e: Throwable) {
            var c: Throwable = e; while (c.cause != null) c = c.cause!!
            out.appendText("CRASH $spec at $last: $c\n   ${c.stackTrace.filter { it.className.contains("kohai") }.take(4).joinToString("\n   ")}\n")
            throw e
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(was)
            out.appendText("$spec pressed $done of $total, windows with a field $windows${if (threads.isEmpty()) "" else " THREADS $threads"}\n" + said.joinToString("") { "    $it\n" })
        }
        check(threads.isEmpty()) { threads.toString() }
    }
}
