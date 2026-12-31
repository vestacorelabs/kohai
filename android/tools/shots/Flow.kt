package labs.vestacore.kohai

import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.test.printToString
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Where the flow tests run: -PshotsServer (an HTTPS server with fresh demo data), its fingerprint in fp.txt next to
 *  the state files, and everyone's password (-PshotsPass, the demo's by default). flow.sh sets them. */
object FlowEnv {
    val server: String get() = System.getProperty("shotsServer")?.takeIf { it.isNotEmpty() } ?: "https://127.0.0.1:8614"
    val fp: String get() = File(File(System.getProperty("shotsDir") ?: "/tmp/kohai-shots/shots").parentFile, "fp.txt").readText().trim()
    /** The public server's own fingerprint; one certificate for both servers needs no second file. */
    val fpPub: String get() = File(File(System.getProperty("shotsDir") ?: "/tmp/kohai-shots/shots").parentFile, "fp_pub.txt").takeIf { it.isFile }?.readText()?.trim() ?: fp
    val pw: String get() = System.getProperty("shotsPass")?.takeIf { it.isNotEmpty() } ?: "Demo-Pass-2026"
}

/** Taps in the app against a real server (https://127.0.0.1:8612, the demo data), and reads back what the server kept. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class Flow {
    @get:Rule val rule = createComposeRule()

    private fun signIn(user: String) {
        Connect.use(FlowEnv.server, FlowEnv.fp)
        Net.forgetSession()
        val r = Net.post("/api/auth/login", JSONObject().put("username", user).put("password", FlowEnv.pw).put("remember", true))
        assertEquals(200, r.code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); val rr = Repo.refresh(); println("REFRESH " + rr.code + " " + Net.get("/api/me").json + " login " + r.json)
    }

    private fun server(user: String): JSONObject = Net.get("/api/state").json!!.getJSONObject("D").getJSONArray("users")
        .let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.first { it.optString("username") == user }

    private fun waitFor(what: () -> Boolean) { repeat(60) { if (what()) return; Thread.sleep(100); rule.waitForIdle() } }

    /** Categories and the accessibility coordinator are screens of the app, and save to the server. */
    @Test fun orgSettingsCategoryAndAccessibilitySave() {
        Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "admin").put("password", FlowEnv.pw).put("remember", true)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); Repo.refresh(); T.follow("he")
        val st = AppState()
        rule.setContent { KohaiTheme("material", "light") { PageBody(st, "settings") } }
        val tick = { rule.waitForIdle() }
        val until = { what: () -> Boolean -> waitFor(what) }
        tick()
        val cats = { Net.get("/api/state").json!!.getJSONObject("D").getJSONArray("cats").let { a -> (0 until a.length()).map { a.getJSONObject(it) } } }
        rule.onNodeWithText(T["s.cat.add"]).performScrollTo().performClick(); tick()
        rule.onNodeWithText(T["s.common.nameEn"]).performTextReplacement("Lasers")
        rule.onNodeWithText(T["s.common.nameHe"]).performTextReplacement("לייזרים")
        rule.onAllNodesWithText(T["set.save"])[1].performScrollTo().performClick(); tick()
        until { cats().any { it.getJSONObject("name").optString("en") == "Lasers" } }
        assertEquals(true, cats().any { it.getJSONObject("name").optString("he") == "לייזרים" })
        rule.onNodeWithText(T["s.ax.f.name"]).performScrollTo().performTextReplacement("רינה")
        rule.onNodeWithText(T["s.ax.f.email"]).performScrollTo().performTextReplacement("rina@example.org")
        rule.onAllNodesWithText(T["set.save"])[1].performScrollTo().performClick()
        val ax = { Net.get("/api/state").json!!.getJSONObject("D").getJSONObject("org").optJSONObject("a11y") }
        until { ax()?.optString("email") == "rina@example.org" }
        assertEquals("רינה", ax()?.optString("name"))
    }

    /** A set given to noa without a path passes at once, and the admin who gave it can respond in the app. */
    @Test fun givenPracticePassesAndTheGiverCanRespond() {
        Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "admin").put("password", FlowEnv.pw).put("remember", true)).code)
        val cat = Net.get("/api/state").json!!.getJSONObject("D").getJSONArray("cats").getJSONObject(0).getString("id")
        val item = JSONObject().put("t", "text").put("q", "למה נותנים למדפסת כתובת קבועה?").put("mode", "review").put("key", org.json.JSONArray())
        val sv = Net.post("/api/drill", JSONObject().put("drill", JSONObject().put("kind", "quiz").put("cat", cat).put("title", "שאלה פתוחה").put("items", org.json.JSONArray().put(item))))
        assertEquals(200, sv.code)
        val did = Net.get("/api/state").json!!.getJSONObject("D").getJSONArray("drills").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.first { it.optString("title") == "שאלה פתוחה" }.getString("id")
        assertEquals(200, Net.post("/api/drill/$did/assign", JSONObject().put("kind", "user").put("target", "p4")).code)
        // noa
        Net.forgetSession(); assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "noa").put("password", FlowEnv.pw).put("remember", true)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); Repo.refresh(); T.follow("he")
        val st = AppState(); var page by androidx.compose.runtime.mutableStateOf("learn")
        rule.setContent { KohaiTheme("material", "light") { if (page == "learn") PageBody(st, "learn") else PageBody(st, "drill", did) } }
        rule.waitForIdle()
        rule.onNodeWithText(T["s.r22.mineT"]).assertExists(); rule.onAllNodesWithText("שאלה פתוחה")[0].assertExists()
        page = "drill"; rule.waitForIdle()
        rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[0].performTextReplacement("כדי שהמחשבים ימצאו אותה גם אחרי הפעלה מחדש")
        rule.onNodeWithText(T["dr.submit"]).performScrollTo().performClick()   // a practice someone gave is handed in ("Submit"), not checked alone
        val passed = { Net.get("/api/state").json!!.getJSONObject("D").optJSONObject("drillres")?.optJSONObject("p4")?.optJSONObject(did)?.optInt("pass") == 1 }
        // given without a path: it passes at once, nothing waits
        waitFor { passed() }
        rule.waitForIdle(); rule.onNodeWithText(T["s.r22.selfNone"]).assertExists()
        // the admin who gave it may respond, as on a post
        Net.forgetSession(); assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "admin").put("password", FlowEnv.pw).put("remember", true)).code)
        Repo.signOut(); Repo.refresh(); page = "learn"; st.changed(); rule.waitForIdle()
        rule.onNodeWithText(T["s.r22.softT"]).assertExists()
        rule.onNodeWithText(T["s.r22.seen"]).performScrollTo().performClick()
        waitFor { Net.get("/api/state").json!!.getJSONObject("D").optJSONArray("dreview")?.optJSONObject(0)?.optString("st") == "ok" }
        assertEquals(true, passed())
    }

    @Test fun languageAndEmailButtonsSave() {
        signIn("dana")
        val st = AppState()
        st.reset(Screen.Main("p:mine"))
        rule.setContent { KohaiTheme("material", "light") { MainScreen(st, (st.top as Screen.Main).tab) } }
        T.follow(Repo.meUser()?.optString("lang"))
        rule.waitForIdle()
        println("TREE " + Repo.me + " " + Repo.list("users").size + "\n" + rule.onRoot().printToString(30).take(3000))
        // English first: the language chips are English and עברית only
        rule.onNodeWithText("עברית").performScrollTo().performClick()
        waitFor { server("dana").optString("lang") == "he" }
        assertEquals("he", server("dana").optString("lang")); assertEquals("he", T.lang)
        rule.onNodeWithText("English").performScrollTo().performClick()
        waitFor { server("dana").optString("lang") == "en" }
        assertEquals("en", server("dana").optString("lang")); assertEquals("en", T.lang)
        rule.onNodeWithText(T["mine.mail.day"]).performScrollTo().performClick()
        waitFor { server("dana").optJSONObject("notif")?.optString("mail") == "day" }
        assertEquals("day", server("dana").optJSONObject("notif")?.optString("mail"))
        rule.onNodeWithText(T["mine.mail.off"]).performScrollTo().performClick()
        waitFor { server("dana").optJSONObject("notif")?.optString("mail") == "off" }
        assertEquals("off", server("dana").optJSONObject("notif")?.optString("mail"))
    }

    private fun reviews() = Net.get("/api/state").json!!.getJSONObject("D").optJSONArray("reviews")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList()

    /** Part twenty: a review is handled from the app's overview, both ways, and the server keeps what the site would. */
    @Test fun aReviewIsSentToTheWriterAndAnotherIsClosed() {
        signIn("admin"); T.follow("he")
        val open = reviews().filter { it.optString("st") == "open" }; assertEquals(true, open.size >= 2)
        val st = AppState()
        rule.setContent { KohaiTheme("material", "light") { androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) { OvReviews(st) } } }
        rule.waitForIdle()
        // sending without a note is refused on the screen, with a note it goes to the writer
        rule.onAllNodesWithText(T["s.rev.old"])[0].performClick(); rule.waitForIdle()
        val by = Repo.shownName(Repo.post(open.first { it.optString("kind") == "report" }.optString("post"))!!.optString("by"))
        rule.onNodeWithText(T["s.rev.send", "a" to by]).performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText(T["s.rev.needNote"]).assertExists()
        rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[0].performTextReplacement("שלב 2: הכפתור נקרא הוספת מכשיר")
        rule.onNodeWithText(T["s.rev.send", "a" to by]).performScrollTo().performClick()
        waitFor { reviews().any { it.optString("st") == "sent" } }
        val sent = reviews().first { it.optString("st") == "sent" }
        assertEquals("System Admin", sent.optString("who"))
        val d = Net.get("/api/state").json!!.getJSONObject("D")
        assertEquals(true, d.getJSONArray("audit").let { a -> (0 until a.length()).any { a.getJSONObject(it).optString("key") == "ev.revSent" } })
        // the other one: fine, close
        rule.waitForIdle(); rule.onAllNodesWithText(T["s.rev.flag"])[0].performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText(T["s.rev.ok"]).performScrollTo().performClick()
        waitFor { reviews().count { it.optString("st") == "open" } == open.size - 2 }
        assertEquals(open.size - 2, reviews().count { it.optString("st") == "open" })
        rule.waitForIdle(); rule.onNodeWithText(T["s.rev.doneT"]).assertExists()
    }

    /** Part twenty: a built-in cover chosen in the profile reaches the server. */
    @Test fun aCoverChosenInTheProfileIsKept() {
        signIn("noa"); T.follow("he")
        val st = AppState()
        rule.setContent { KohaiTheme("material", "light") { ProfileCover(st, Repo.meUser()!!) } }
        rule.waitForIdle()
        rule.onNodeWithText(T["s.bn.change"]).performClick(); rule.waitForIdle()
        rule.onNodeWithText(T["s.bn.sky"]).performClick()
        waitFor { server("noa").optString("bannerPreset") == "sky" }
        assertEquals("sky", server("noa").optString("bannerPreset"))
    }

    /** Part twenty: a guide written in the app for units chosen there; the content check stops a password first. */
    @Test fun aGuideForChosenUnitsIsCheckedAndPublished() {
        signIn("admin"); T.follow("he")
        val st = AppState(); st.reset(Screen.New)
        rule.setContent { KohaiTheme("material", "light") { NewPostScreen(st) } }
        rule.waitForIdle()
        val fields = rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())
        fields[0].performTextReplacement("בדיקת פרסום ליחידות")
        fields[1].performTextReplacement("שלב 1: נכנסים עם הסיסמה: Qwerty123!")
        rule.waitForIdle()
        rule.onAllNodesWithText(Repo.name(Repo.cats()[0], "he"))[0].performScrollTo().performClick()
        rule.onNodeWithText(T["s.r10.v.pick"]).performScrollTo().performClick(); rule.waitForIdle()
        val unit = flatUnits().last().first
        rule.onAllNodesWithText(Repo.name(unit, "he")).onLast().performScrollTo().performClick(); rule.waitForIdle()
        // a password in the text: the check shows it and nothing is sent
        rule.onNodeWithText(T["s.chk.pwVal.t"]).assertExists()
        rule.onNodeWithText(T["s.r10.pub.guide"]).performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText(T["s.chk.cant"]).assertExists()
        val posts = { Net.get("/api/state").json!!.getJSONObject("D").getJSONArray("extra").let { a -> (0 until a.length()).map { a.getJSONObject(it) } } }
        assertEquals(false, posts().any { it.optString("title") == "בדיקת פרסום ליחידות" })
        // fixed: it is published for the chosen unit only
        rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[1].performTextReplacement("שלב 1: מנתקים מהחשמל. שלב 2: מחברים מחדש")
        rule.waitForIdle()
        rule.onNodeWithText(T["s.new.ok"]).assertExists()
        rule.onNodeWithText(T["s.r10.pub.guide"]).performScrollTo().performClick()
        waitFor { posts().any { it.optString("title") == "בדיקת פרסום ליחידות" } }
        val p = posts().first { it.optString("title") == "בדיקת פרסום ליחידות" }
        assertEquals("units", p.optString("vis")); assertEquals(unit.optString("id"), p.getJSONArray("units").optString(0)); assertEquals(1, p.getJSONArray("units").length())
        assertEquals(2, p.getJSONArray("steps").length())
    }
}

/** The search, what a unit's manager sees, and the words of a refusal, on the real screens. */
@RunWith(RobolectricTestRunner::class)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class Finds {
    @get:Rule val rule = createComposeRule()
    private fun signIn(user: String) {
        Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", user).put("password", FlowEnv.pw).put("remember", true)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); assertEquals(200, Repo.refresh().code); T.lang = "en"
    }
    private fun shown(t: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty()

    @Test fun wordsInAnyOrderFindThePostOnTheHomeScreen() {
        signIn("ron"); val st = AppState(); st.reset(Screen.Main())
        rule.setContent { KohaiTheme("material", "light") { KohaiRoot(st) } }; rule.waitForIdle()
        // the search button of the home screen opens the search window
        rule.onAllNodes(androidx.compose.ui.test.hasClickAction() and androidx.compose.ui.test.hasContentDescription(T["s.gs.open"]))[0].performClick(); rule.waitForIdle()
        val title = Repo.post("g1")!!.optString("title")
        // only inside the search window: the home screen behind it shows the same title
        fun found(t: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(t, substring = true) and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.isPopup())).fetchSemanticsNodes().isNotEmpty()
        for (q in listOf("printer ip", "ip printer", "network connect", "PRINTER  address")) {
            rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[0].performTextReplacement(q)
            repeat(6) { Thread.sleep(150); rule.mainClock.advanceTimeBy(400); rule.waitForIdle() }
            assertEquals("'$q' did not find the guide", true, found(title))
        }
        rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[0].performTextReplacement("zebra toaster")
        repeat(6) { Thread.sleep(150); rule.mainClock.advanceTimeBy(400); rule.waitForIdle() }
        assertEquals(false, found(title))
    }

    @Test fun aManagerOfAUnitSeesOnlyItsPeople() {
        signIn("dana"); val st = AppState()
        rule.setContent { KohaiTheme("material", "light") { PageBody(st, "people") } }; rule.waitForIdle()
        assertEquals(setOf("p2", "p3", "p6"), Repo.list("users").filter { Repo.seesUser(it) }.map { it.optString("id") }.filter { it.length == 2 }.toSet())  // the demo people; other tests add their own
        assertEquals(true, shown("Yossi Cohen")); assertEquals(false, shown("Eli Mizrahi"))
        for (u in Repo.list("users")) assertEquals(u.optString("id"), Repo.seesActivity(u), Net.get("/api/person/${u.optString("id")}/activity").code == 200)
        signIn("admin"); assertEquals(Repo.list("users").size, Repo.list("users").count { Repo.seesUser(it) })
        for (u in Repo.list("users")) assertEquals(200, Net.get("/api/person/${u.optString("id")}/activity").code)
    }

    @Test fun aRefusalIsSaidInWords() {
        signIn("ron")
        for (l in listOf("en", "he")) { T.lang = l
            val r = Repo.edit(listOf("org")) { p -> p.getJSONObject("org").put("logDays", 800) }
            assertEquals(false, r.ok); assertEquals("org", r.code()); org.junit.Assert.assertNotEquals("org", r.err()); assertEquals(T["err.generic"], r.err()) }
        T.lang = "en"
    }

    @Test fun oneIsSaidAsOne() {
        T.lang = "en"
        assertEquals(false, listOf("steps.found", "rem.d", "s.steps.found", "s.rem.d", "ppl.count", "aud.count", "s.aud.count").map { T[it, "n" to 1] }.any { Regex("1 (steps|posts|people|answers)").containsMatchIn(it) })
        T.lang = "he"
        assertEquals(false, listOf("steps.found", "rem.d", "s.steps.found", "s.rem.d", "ppl.count", "aud.count", "s.aud.count").map { T[it, "n" to 1] }.any { it.contains("1 ") })
        T.lang = "en"
    }

    @Test fun theSampleButtonFollowsTheLanguageOfTheApp() {
        signIn("admin")
        for ((l, title) in listOf("he" to "חיבור מדפסת רשת לפי כתובת IP", "en" to "Connect a network printer by its IP address")) {
            assertEquals(200, Net.post("/api/admin/sample", JSONObject().put("op", "load").put("lang", l)).code); Repo.refresh()
            assertEquals(title, Repo.post("smp-g1")!!.optString("title"))
            assertEquals(200, Net.post("/api/admin/sample", JSONObject().put("op", "remove").put("lang", l)).code); Repo.refresh()
            assertEquals(null, Repo.post("smp-g1"))
        }
    }
}

/** Signing up to a public network in the app, up to the code (the code itself goes by mail). Needs a public server with
 *  sign-up open: -PshotsPub=https://127.0.0.1:8615, the same certificate as the other one. */
@RunWith(RobolectricTestRunner::class)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h2400dp-xhdpi")
class SignUp {
    // No compose test rule: the rule runs a screen's effects off the main thread, and what a real answer of the server
    // changes there is not drawn. Here the screen runs in an activity on the main looper, as on a phone.
    private lateinit var act: androidx.activity.ComponentActivity
    private fun nodes(): List<androidx.compose.ui.semantics.SemanticsNode> {
        fun find(v: android.view.View): androidx.compose.ui.node.RootForTest? = v as? androidx.compose.ui.node.RootForTest
            ?: (v as? android.view.ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { find(g.getChildAt(it)) } }
        val out = ArrayList<androidx.compose.ui.semantics.SemanticsNode>()
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) { out.add(n); n.children.forEach { walk(it) } }
        val root = find(act.window.decorView)!!; root.measureAndLayoutForTest()
        walk(root.semanticsOwner.rootSemanticsNode); return out
    }
    private fun words(n: androidx.compose.ui.semantics.SemanticsNode) = n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.joinToString(" ") { it.text }.orEmpty()
    private fun settle() = repeat(15) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(300, java.util.concurrent.TimeUnit.MILLISECONDS) }
    private fun wait(t: String) { for (i in 0 until 20) { if (nodes().any { words(it) == t }) return; settle() } }
    private fun press(t: String) { wait(t); nodes().last { words(it) == t && it.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick) }.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke(); settle() }
    private fun put(label: String, v: String) { nodes().first { words(it) == label && it.config.contains(androidx.compose.ui.semantics.SemanticsActions.SetText) }.config[androidx.compose.ui.semantics.SemanticsActions.SetText].action!!.invoke(androidx.compose.ui.text.AnnotatedString(v)); settle() }
    private fun sees(t: String) { wait(t); assertEquals("'$t' is not on the screen: " + nodes().map { words(it) }.filter { it.isNotEmpty() }, true, nodes().any { words(it) == t }) }

    @Test fun signingUpAsksForTheTermsAndThenForTheCode() {
        val pub = System.getProperty("shotsPub").orEmpty(); org.junit.Assume.assumeTrue(pub.isNotEmpty())
        Connect.use(pub, FlowEnv.fpPub); Net.forgetSession(); T.lang = "en"
        Repo.init(KohaiApp.ctx); Repo.signOut()
        val st = AppState(); st.reset(Screen.Login)
        act = org.robolectric.Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup().get()
        act.setContent { KohaiTheme("material", "light") { KohaiRoot(st) } }; settle()
        press(T["s.pn.regLink"])
        put(T["s.pn.name"], "Tal App"); put(T["s.pn.mail"], "tal.app@mail.example"); put(T["login.pw"], "Violet-Kettle-48-river"); put(T["mine.pwNew2"], "Violet-Kettle-48-river")
        press(T["s.pn.regGo"]); sees(T["s.pn.needTerms"])
        nodes().first { it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.ToggleableState) }.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke(); settle()
        press(T["s.pn.regGo"]); sees(T["s.pn.codeT"])
        put(T["s.pn.vfCode"], "000000"); press(T["s.pn.codeGo"]); sees(T["s.pn.codeT"])   // a wrong code does not sign in
        assertEquals(false, Repo.signedIn)
        act.finish(); settle(); Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()   // the tests after this one use the other server
    }
}

/** The new screens' saves, through the same calls the screens make, against the real server. */
@RunWith(RobolectricTestRunner::class)
@Config(application = ShotApp::class, sdk = [34])
class Saves {
    private fun signIn(user: String) {
        Connect.use(FlowEnv.server, FlowEnv.fp)
        Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", user).put("password", FlowEnv.pw).put("remember", true)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); assertEquals(200, Repo.refresh().code)
    }

    @Test fun onboardingTaskGoesToTheMentorAndComesBackApproved() {
        signIn("ron")
        val item = Repo.myPath().first { it.optString("kind") == "task" && Repo.stateOf(Repo.me, it.optString("id")) == "" }.optString("id")
        val me = Repo.me
        val r = Repo.edit(listOf("onboard", "pnotes")) { x ->
            val ob = x.getJSONObject("onboard"); ob.put(me, (ob.optJSONObject(me) ?: JSONObject()).put(item, "wait"))
            val pn = x.getJSONObject("pnotes"); pn.put(me, (pn.optJSONObject(me) ?: JSONObject()).put(item, JSONObject().put("sub", "Installed it at desk 4, test page printed").put("photo", "").put("fb", "")))
        }
        assertEquals(200, r.code); assertEquals("wait", Repo.stateOf(me, item))
        signIn("yossi")
        val back = Repo.edit(listOf("onboard", "pnotes")) { x ->
            x.getJSONObject("onboard").optJSONObject(me)?.remove(item)
            val pn = x.getJSONObject("pnotes"); val n = pn.optJSONObject(me) ?: JSONObject(); n.put(item, (n.optJSONObject(item) ?: JSONObject()).put("fb", "Add the photo")); pn.put(me, n)
        }
        assertEquals(200, back.code); assertEquals("", Repo.stateOf(me, item)); assertEquals("Add the photo", Repo.pnote(me, item).optString("fb"))
        val ok = Repo.edit(listOf("onboard")) { x -> val ob = x.getJSONObject("onboard"); ob.put(me, (ob.optJSONObject(me) ?: JSONObject()).put(item, "done")) }
        assertEquals(200, ok.code); assertEquals("done", Repo.stateOf(me, item))
    }

    @Test fun aManagerAddsAPersonAUnitAStageAndAPath() {
        signIn("admin")
        val uid = Repo.newId("p")
        val add = Repo.edit(listOf("users", "assign", "mentor")) { p ->
            p.getJSONArray("users").put(JSONObject().put("id", uid).put("username", "tal" + (100..999).random()).put("display", "Tal Test").put("email", "tal@example.com").put("phone", "")
                .put("units", org.json.JSONArray().put("u2")).put("region", "").put("pw", "Tmp-4821-ab").put("mustChange", true).put("blocked", false).put("lang", "en")
                .put("theme", "material").put("mode", "device").put("fails", 0).put("lockUntil", 0))
            p.getJSONArray("assign").put(JSONObject().put("user", uid).put("role", "member").put("scope", "org"))
            p.getJSONObject("mentor").put(uid, "p3")
        }
        assertEquals(add.json.toString(), 200, add.code); assertEquals("Tal Test", Repo.user(uid)?.optString("display"))
        val unit = Repo.edit(listOf("units")) { p -> p.getJSONArray("units").put(JSONObject().put("id", Repo.newId("u")).put("name", JSONObject().put("en", "Night shift").put("he", "משמרת לילה")).put("parent", "u4")) }
        assertEquals(200, unit.code); assertEquals(true, Repo.units().any { it.optJSONObject("name")?.optString("en") == "Night shift" })
        val stages = Repo.edit(listOf("org")) { p -> p.getJSONObject("org").put("stages", org.json.JSONArray()
            .put(JSONObject().put("id", "day").put("en", "Day one").put("he", "יום ראשון").put("day", 0)).put(JSONObject().put("id", "week").put("en", "Week one").put("he", "שבוע ראשון").put("day", 1))
            .put(JSONObject().put("id", "month").put("en", "Month one").put("he", "חודש ראשון").put("day", 7))) }
        assertEquals(200, stages.code); assertEquals("Day one", Repo.stages()[0].optString("en"))
        val path = Repo.edit(listOf("paths")) { p -> p.getJSONObject("paths").put("unit:u4", org.json.JSONArray().put(JSONObject().put("id", "pi_t1").put("stage", "day").put("kind", "note").put("en", "Meet the desk").put("he", "להכיר את המוקד"))) }
        assertEquals(path.json.toString(), 200, path.code); assertEquals(1, Repo.pathItems("unit:u4").size)
    }

    @Test fun aTemporaryPasswordIsReplacedInTheApp() {
        signIn("admin")
        val uid = Repo.newId("p"); val un = "tmp" + (1000..9999).random()
        val add = Repo.edit(listOf("users", "assign")) { p ->
            p.getJSONArray("users").put(JSONObject().put("id", uid).put("username", un).put("display", "Temp $un").put("email", "$un@example.com").put("phone", "")
                .put("units", org.json.JSONArray().put("u2")).put("region", "").put("pw", "Tmp-4821-ab").put("mustChange", true).put("blocked", false).put("lang", "en")
                .put("theme", "material").put("mode", "device").put("fails", 0).put("lockUntil", 0))
            p.getJSONArray("assign").put(JSONObject().put("user", uid).put("role", "member").put("scope", "org"))
        }
        assertEquals(add.json.toString(), 200, add.code)
        Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", un).put("password", "Tmp-4821-ab")).code)
        assertEquals(true, Net.get("/api/me").json?.optBoolean("mustChange"))
        val weak = setFirstPassword("abc"); assertEquals(false, weak.ok)
        val r = setFirstPassword("Violet-Kettle-48-river"); assertEquals(r.json.toString(), 200, r.code)
        assertEquals(false, Net.get("/api/me").json?.optBoolean("mustChange"))
        Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", un).put("password", "Violet-Kettle-48-river")).code)
    }

    @Test fun commentsSolvedAndTheAnswerThatWorked() {
        signIn("noa")
        val c = Repo.edit(listOf("comments")) { x -> val all = x.getJSONObject("comments"); all.put("g2", (all.optJSONArray("g2") ?: org.json.JSONArray()).put(org.json.JSONArray().put("x").put("Worked for me too"))) }
        assertEquals(c.json.toString(), 200, c.code)
        val last = Repo.D.getJSONObject("comments").getJSONArray("g2").let { it.getJSONArray(it.length() - 1) }
        assertEquals("Worked for me too", last.getString(1)); assertEquals(Repo.meUser()!!.optString("display"), last.getString(0))   // the server signs the name
        val before = Repo.post("g1")!!.optInt("saved")
        assertEquals(200, Repo.edit(listOf("solved")) { x -> x.getJSONObject("solved").put("g1", 1) }.code)
        assertEquals(1, Repo.D.getJSONObject("solved").optInt("g1")); assertEquals(before, Repo.post("g1")!!.optInt("saved"))
        val acc = Repo.edit(listOf("accept")) { x -> x.getJSONObject("accept").put("q1", "") }   // noa asked q1
        assertEquals(acc.json.toString(), 200, acc.code)
        assertEquals(200, Repo.edit(listOf("accept")) { x -> x.getJSONObject("accept").put("q1", "q1a") }.code)
    }

    @Test fun aPracticeSetIsCheckedByTheServer() {
        signIn("admin")
        val mk = Net.post("/api/drill", JSONObject().put("drill", JSONObject().put("title", "Flow set").put("kind", "quiz").put("cat", "print").put("items", org.json.JSONArray()
            .put(JSONObject().put("t", "one").put("q", "Pick the first").put("opts", org.json.JSONArray().put("a").put("b")).put("key", 0))
            .put(JSONObject().put("t", "tf").put("q", "True?").put("key", true)))))
        assertEquals(mk.json.toString(), 200, mk.code)
        Repo.refresh()
        val d = Repo.list("drills").first { it.optString("title") == "Flow set" }
        val items = d.getJSONArray("items")
        val r = Net.post("/api/drill/" + d.optString("id") + "/check", JSONObject().put("answers", JSONObject().put(items.getJSONObject(0).optString("id"), 0).put(items.getJSONObject(1).optString("id"), true)))
        assertEquals(r.json.toString(), 200, r.code); assertEquals(true, r.json?.optBoolean("pass"))
    }

    @Test fun aPostIsWrittenEditedDeletedAndRestored() {
        signIn("dana")
        val p = Repo.build(Repo.Draft("issue", "Scanner drops the network", "After sleep the scanner is gone", "net", "org", null, tags = listOf("scanner", "wifi"), fixed = true, fix = "Turn off power saving"))
        val pub = Repo.publish(p, "net"); assertEquals(pub.json.toString(), 200, pub.code)
        val id = p.optString("id")
        assertEquals("Turn off power saving", Repo.post(id)?.optString("fix")); assertEquals(2, Repo.post(id)?.optJSONArray("tags")?.length())
        val ed = Repo.edit(listOf("extra")) { x -> val all = x.getJSONArray("extra"); for (i in 0 until all.length()) all.optJSONObject(i)?.takeIf { it.optString("id") == id }?.put("title", "Scanner drops off the network") }
        assertEquals(ed.json.toString(), 200, ed.code); assertEquals("Scanner drops off the network", Repo.post(id)?.optString("title"))
        val del = Repo.edit(listOf("trash")) { x -> x.getJSONObject("trash").put(id, JSONObject().put("by", "x").put("at", System.currentTimeMillis()).put("reason", "").put("note", "").put("mine", true)) }
        assertEquals(del.json.toString(), 200, del.code); assertEquals(true, Repo.trashed(id)); assertEquals(false, Repo.posts().any { it.optString("id") == id })
        val back = Repo.edit(listOf("trash")) { x -> x.getJSONObject("trash").remove(id) }
        assertEquals(back.json.toString(), 200, back.code); assertEquals(false, Repo.trashed(id))
        assertEquals(200, Repo.edit(listOf("recent")) { x -> x.put("recent", org.json.JSONArray().put(id).put("g1")) }.code)
        assertEquals(id, Repo.D.optJSONArray("recent")?.optString(0))
        // someone else's post: a member cannot delete it, an admin can, with a reason
        signIn("noa")
        val no = Repo.edit(listOf("trash")) { x -> x.getJSONObject("trash").put(id, JSONObject().put("by", "x").put("at", 1).put("reason", "old").put("note", "").put("mine", false)) }
        assertEquals(false, no.ok)
        signIn("admin")
        val yes = Repo.edit(listOf("trash", "inbox")) { x -> x.getJSONObject("trash").put(id, JSONObject().put("by", "x").put("at", System.currentTimeMillis()).put("reason", "old").put("note", "").put("mine", false))
            x.getJSONObject("inbox").put("דנה לוי", org.json.JSONArray().put(JSONObject().put("at", 1).put("x", "t").put("reason", "old").put("note", "").put("by", "System Admin"))) }
        assertEquals(yes.json.toString(), 200, yes.code)
    }

    @Test fun aPostWrittenWithoutSignalAndRefusedLaterIsKeptWithTheReason() {
        signIn("dana")
        val bad = Repo.build(Repo.Draft("issue", "Refused later", "Run <script>alert(1)</script> on the printer", "print", "org", null))
        val good = Repo.build(Repo.Draft("issue", "Sent later", "Hold the button for 5 seconds.", "print", "org", null))
        Repo.queue(bad, "print"); Repo.queue(good, "print")
        assertEquals(1, Repo.flush()); assertEquals(0, Repo.pending())
        val r = Repo.refused()
        assertEquals(1, r.size); assertEquals("Refused later", r[0].getJSONObject("p").optString("title"))
        val why = r[0].getJSONArray("why").let { a -> (0 until a.length()).map { a.optString(it) } }
        T.lang = "en"; println("WHY " + why + " -> " + deniedText(why))
        assertEquals(false, deniedText(why).contains(":")); assertEquals(false, deniedText(why).startsWith("s."))
        Repo.dropRefused(bad.optString("id")); assertEquals(0, Repo.refused().size)
        Repo.refresh(); assertEquals(true, Repo.posts().any { it.optString("title") == "Sent later" })
    }

    @Test fun anItemsQuestionsAreReadAndSavedBack() {
        signIn("admin")
        val g = Net.get("/api/admin/quiz/a2"); assertEquals(200, g.code)
        val qs = g.json!!.getJSONArray("qs"); assertEquals(3, qs.length())
        assertEquals(true, qs.getJSONObject(0).getJSONObject("o").getJSONArray("he").length() >= 2)
        val r = Net.post("/api/admin/quiz/a2", JSONObject().put("qs", qs)); assertEquals(r.json.toString(), 200, r.code)
    }
}

/** Screens that only need to open without crashing and show their main parts. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class Opens {
    @get:Rule val rule = createComposeRule()
    @Test fun theBellOpensACardAndThePostHasComments() {
        Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "dana").put("password", FlowEnv.pw)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); Repo.refresh(); T.lang = "en"
        val st = AppState(); st.reset(Screen.Main("home"))
        rule.setContent { KohaiTheme("material", "light") { when (val x = st.top) { is Screen.Main -> MainScreen(st, x.tab); is Screen.Post -> PostScreen(st, x.id); else -> {} } } }
        rule.onNode(androidx.compose.ui.test.hasContentDescription("Notifications")).performClick()
        rule.waitForIdle()
        rule.onAllNodes(androidx.compose.ui.test.hasText("Notifications")).fetchSemanticsNodes().let { assertEquals(true, it.isNotEmpty()) }
        st.reset(Screen.Post("g1")); rule.waitForIdle()
        rule.onNodeWithText("This solved it").performScrollTo().assertExists()
        rule.onNodeWithText("Add a comment").performScrollTo().assertExists()
    }

    @Test fun picturesWithARealServer() {
        Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
        val st = AppState(); st.reset(Screen.Login)
        T.lang = "he"
        rule.setContent { KohaiTheme("material", "light") { val k = LocalLook.current
            androidx.compose.material3.Surface(androidx.compose.ui.Modifier.fillMaxSize().drawBehind { lookBackground(k) }, color = androidx.compose.ui.graphics.Color.Transparent, contentColor = k.text) {
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides if (T.rtl) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    when (val x = st.top) { Screen.Login -> LoginScreen(st); is Screen.Main -> MainScreen(st, x.tab); is Screen.Page -> PageScreen(st, x); else -> {} } } } } }
        fun shot(name: String) { repeat(25) { Thread.sleep(100); rule.waitForIdle() }; rule.onRoot().captureRoboImage("/tmp/kohai-shots/shots/$name.png") }
        File("/tmp/kohai-shots/shots").mkdirs()
        shot("login-he")
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "admin").put("password", FlowEnv.pw)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); Repo.refresh()
        st.reset(Screen.Main("p:overview")); shot("overview-he")
        T.lang = "en"; st.reset(Screen.Main("p:overview")); shot("overview-en")
        st.reset(Screen.Page("privacy")); shot("privacy-en")
        st.reset(Screen.Page("pquiz", "a2")); shot("pquiz-en")
    }

    @Test fun aPracticeSetOfEveryTypeIsOpenedChangedAndSavedInTheApp() {
        Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "admin").put("password", FlowEnv.pw)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); Repo.refresh(); T.lang = "en"
        val A = { v: List<Any> -> org.json.JSONArray(v) }
        val bmp = android.graphics.Bitmap.createBitmap(80, 60, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF3366AA.toInt()) }
        val png = java.io.ByteArrayOutputStream().also { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        val img = "data:image/png;base64," + android.util.Base64.encodeToString(png, android.util.Base64.NO_WRAP)
        val items = org.json.JSONArray()
            .put(JSONObject().put("t", "info").put("q", "Before you start").put("body", "Read this first."))
            .put(JSONObject().put("t", "one").put("q", "Pick one").put("opts", A(listOf("a", "b", "c"))).put("key", 1))
            .put(JSONObject().put("t", "many").put("q", "Pick several").put("opts", A(listOf("a", "b", "c"))).put("key", A(listOf(0, 2))))
            .put(JSONObject().put("t", "tf").put("q", "Is it false?").put("key", false))
            .put(JSONObject().put("t", "order").put("q", "Order").put("opts", A(listOf("first", "second", "third"))))
            .put(JSONObject().put("t", "text").put("q", "Write it").put("key", A(listOf("toner", "ink"))))
            .put(JSONObject().put("t", "do").put("q", "Do it"))
            .put(JSONObject().put("t", "match").put("q", "Match").put("pairs", A(listOf(A(listOf("L1", "R1")), A(listOf("L2", "R2")), A(listOf("L3", "R3"))))))
            .put(JSONObject().put("t", "hot").put("q", "Find it").put("img", img).put("ar", 0.75).put("key", A(listOf(JSONObject().put("x", 0.5).put("y", 0.5).put("r", 0.08)))))
            .put(JSONObject().put("t", "scene").put("q", "A scene").put("steps", A(listOf(
                JSONObject().put("text", "Step one").put("choices", A(listOf(JSONObject().put("c", "go on").put("fb", "ok").put("go", 1), JSONObject().put("c", "wrong").put("fb", "no").put("go", "bad")))),
                JSONObject().put("text", "Step two").put("choices", A(listOf(JSONObject().put("c", "finish").put("fb", "").put("go", "end"), JSONObject().put("c", "wrong").put("fb", "").put("go", "bad"))))))))
            .put(JSONObject().put("t", "card").put("q", "Front").put("back", "Back"))
        val mk = Net.post("/api/drill", JSONObject().put("drill", JSONObject().put("title", "Every type").put("kind", "walk").put("cat", "print").put("desc", "All of them").put("items", items)))
        assertEquals(mk.json.toString(), 200, mk.code)
        val id = mk.json!!.optString("id")
        fun kept() = Net.get("/api/drill/$id/edit").json!!.getJSONObject("drill")
        // what the server gives back for editing, without the ids and the shuffles the server makes itself
        fun shape(d: JSONObject) = (0 until d.getJSONArray("items").length()).map { d.getJSONArray("items").getJSONObject(it) }.joinToString("|") { o ->
            val t = o.optString("t")
            t + ":" + o.optString("q") + ":" + o.optString("body") + ":" + when (t) {
                "match" -> (0 until o.getJSONArray("left").length()).joinToString(",") { i -> o.getJSONArray("left").optString(i) + "=" + o.getJSONArray("right").optString(o.getJSONArray("key").optInt(i)) }
                "hot" -> o.optDouble("ar").toString() + o.optJSONArray("key")
                "scene" -> o.optJSONArray("steps").toString()
                "card" -> o.optString("back")
                else -> "" + o.optJSONArray("opts") + o.opt("key")
            } }
        val before = shape(kept())
        Repo.refresh()
        val st = AppState(); st.reset(Screen.Main("p:learn")); st.go(Screen.Page("drilledit", id))
        rule.setContent { KohaiTheme("material", "light") { val k = LocalLook.current
            androidx.compose.material3.Surface(androidx.compose.ui.Modifier.fillMaxSize().drawBehind { lookBackground(k) }, color = androidx.compose.ui.graphics.Color.Transparent, contentColor = k.text) {
                when (val x = st.top) { is Screen.Main -> MainScreen(st, x.tab); is Screen.Page -> PageScreen(st, x); else -> {} } } } }
        repeat(30) { Thread.sleep(100); rule.waitForIdle() }
        File("/tmp/kohai-shots/shots").mkdirs()
        rule.onRoot().captureRoboImage("/tmp/kohai-shots/shots/drilledit-en.png")
        rule.onNode(androidx.compose.ui.test.hasText("Every type")).performScrollTo().performTextReplacementCompat("Every type, edited")
        rule.onNodeWithText("Save the practice set").performScrollTo()
        rule.onRoot().captureRoboImage("/tmp/kohai-shots/shots/drilledit-end-en.png")
        rule.onNodeWithText("Save the practice set").performClick()
        repeat(60) { if (kept().optString("title") == "Every type, edited") return@repeat; Thread.sleep(100); rule.waitForIdle() }
        val now = kept()
        assertEquals("Every type, edited", now.optString("title")); assertEquals("walk", now.optString("kind")); assertEquals("All of them", now.optString("desc"))
        assertEquals(before, shape(now))
        // a new set written in the app: the server's refusal names the item, then it is saved
        T.lang = "he"; st.reset(Screen.Main("p:learn")); st.go(Screen.Page("drilledit", ""))
        repeat(10) { Thread.sleep(100); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("/tmp/kohai-shots/shots/drillnew-he.png")
        rule.onNodeWithText(T["s.db.save"]).performScrollTo().performClick()
        repeat(20) { Thread.sleep(100); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("/tmp/kohai-shots/shots/drillnew-err-he.png")
        rule.onNodeWithText(T["s.drill:title"]).assertExists()
    }
    @Test fun aStickerWithALogoIsDrawnAndItsCodeStillReads() {
        Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "admin").put("password", FlowEnv.pw)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); Repo.refresh(); T.lang = "he"
        // a logo, saved the way the page saves it
        val lb = android.graphics.Bitmap.createBitmap(300, 120, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF0053C5.toInt()) }
        val png = java.io.ByteArrayOutputStream().also { lb.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        val r = Repo.edit(listOf("logos")) { p -> p.put("logos", org.json.JSONArray().put(JSONObject().put("id", "lgflow1").put("name", "Flow logo").put("src", "data:image/png;base64," + android.util.Base64.encodeToString(png, android.util.Base64.NO_WRAP)).put("r9", 1))) }
        assertEquals(r.json.toString(), 200, r.code); Repo.refresh()
        val src = Repo.list("logos").first { it.optString("id") == "lgflow1" }.optString("src")
        assertEquals(true, src.startsWith("/api/media/"))
        val logo = Repo.picture(src)!!.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
        val post = Repo.posts().first { it.optString("type") == "guide" && it.optString("vis") != "public" }
        val link = Net.base + "/?page=post&id=" + post.optString("id")
        for (mid in listOf(false, true)) {
            val b = stickerBitmap(link, post.optString("title"), post.optString("lang") == "he", "סורקים ומקבלים את המדריך למוצר", logo, mid)!!
            File("/tmp/kohai-shots/shots").mkdirs(); File("/tmp/kohai-shots/shots/sticker-$mid.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
            val read = com.google.zxing.qrcode.QRCodeReader().decode(com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(com.google.zxing.RGBLuminanceSource(b.width, b.height, px))),
                mapOf(com.google.zxing.DecodeHintType.TRY_HARDER to true))
            assertEquals(link, read.text)
        }
        val st = AppState(); st.reset(Screen.Main("p:qr"))
        rule.setContent { KohaiTheme("material", "light") { val k = LocalLook.current
            androidx.compose.material3.Surface(androidx.compose.ui.Modifier.fillMaxSize().drawBehind { lookBackground(k) }, color = androidx.compose.ui.graphics.Color.Transparent, contentColor = k.text) {
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
                    when (val x = st.top) { is Screen.Main -> MainScreen(st, x.tab); is Screen.Page -> PageScreen(st, x); else -> {} } } } } }
        repeat(10) { Thread.sleep(100); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("/tmp/kohai-shots/shots/sticker-list-he.png")
        rule.onNodeWithText(post.optString("title")).performScrollTo().performClick()
        repeat(25) { Thread.sleep(100); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("/tmp/kohai-shots/shots/sticker-he.png")
        rule.onNodeWithText(T["bt.go"]).performScrollTo()
        rule.onRoot().captureRoboImage("/tmp/kohai-shots/shots/sticker-he2.png")
    }

}

/** What the app hands to a printer: the dots for a thermal printer, and the page for Android's print system. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = ShotApp::class, sdk = [34])
class Prints {
    /** The sign-in code from a gallery picture: a screenshot, a dark one, a big photo with a small code, no code at all. */
    @Test fun aSignInCodeIsReadFromAPicture() {
        val code = "kohai://setup?s=https%3A%2F%2F127.0.0.1%3A8614&fp=" + "ab".repeat(32) + "&u=dana"
        fun pic(w: Int, h: Int, side: Int, dark: Boolean = false, text: String? = code): android.net.Uri {
            val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            val on = if (dark) -1 else 0xFF000000.toInt(); val off = if (dark) 0xFF000000.toInt() else -1
            b.eraseColor(off)
            if (text != null) { val m = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, side, side)
                val px = IntArray(side * side) { if (m.get(it % side, it / side)) on else off }; b.setPixels(px, 0, side, w - side - 20, h - side - 20, side, side) }
            val f = File(KohaiApp.ctx.cacheDir, "qr-$w-$dark-${text != null}.png"); f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
            return android.net.Uri.fromFile(f)
        }
        assertEquals("a screenshot", code, qrInPicture(KohaiApp.ctx, pic(1080, 2340, 600)))
        assertEquals("a dark screenshot", code, qrInPicture(KohaiApp.ctx, pic(1080, 2340, 600, dark = true)))
        assertEquals("a big photo", code, qrInPicture(KohaiApp.ctx, pic(6000, 4000, 420)))
        assertEquals("no code", null, qrInPicture(KohaiApp.ctx, pic(800, 800, 100, text = null)))
        assertEquals("not a picture", null, qrInPicture(KohaiApp.ctx, android.net.Uri.fromFile(File(KohaiApp.ctx.cacheDir, "none.png"))))
    }

    @Test fun theDotsForAThermalPrinterAreTheCommandTheSiteSends() {
        // left half black, right half white, 200 x 100 -> 384 x 192 dots, 48 bytes a row
        val b = android.graphics.Bitmap.createBitmap(200, 100, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }
        android.graphics.Canvas(b).drawRect(0f, 0f, 100f, 100f, android.graphics.Paint().apply { color = android.graphics.Color.BLACK })
        val d = BtPrint.data(b, 384)
        assertEquals(listOf(0x1b, 0x40, 0x1d, 0x76, 0x30, 0, 48, 0, 192, 0), d.take(10).map { it.toInt() and 255 })
        assertEquals(2 + 8 + 48 * 192 + 3, d.size)
        assertEquals(listOf(0x0a, 0x0a, 0x0a), d.takeLast(3).map { it.toInt() })
        for (y in listOf(0, 95, 191)) {
            assertEquals(0xFF, d[10 + y * 48 + 2].toInt() and 255); assertEquals(0xFF, d[10 + y * 48 + 22].toInt() and 255)   // black: dots on
            assertEquals(0, d[10 + y * 48 + 26].toInt() and 255); assertEquals(0, d[10 + y * 48 + 47].toInt() and 255)        // white: none
        }
        // a real sticker: the code is there (a fair share of dots on), at 576 too
        val s = stickerBitmap("https://kohai.example/?page=post&id=g1", "Printer by IP", false, "Scan to open the product guide", null, false)!!
        for (w in listOf(384, 576)) {
            val x = BtPrint.data(s, w); val bw = w / 8; val h = (x[8].toInt() and 255) or ((x[9].toInt() and 255) shl 8)
            assertEquals(Math.round(w.toFloat() * s.height / s.width), h); assertEquals(13 + bw * h, x.size)
            val on = x.drop(10).dropLast(3).sumOf { Integer.bitCount(it.toInt() and 255) }.toDouble() / (w * h)
            assertEquals("share of dark dots $on", true, on > .15 && on < .6)
        }
    }

    @Test fun theThermalStickerHasBiggerTextAndItsDotsStillRead() {
        assertEquals(listOf("חיבור מדפסת רשת", "לפי כתובת IP"), stickerLines("חיבור מדפסת רשת לפי כתובת IP", 26))
        assertEquals(listOf("Short title"), stickerLines("Short title", 26))
        val link = "https://192.168.1.48:8443/?page=post&id=g1"
        val normal = stickerBitmap(link, "חיבור מדפסת רשת לפי כתובת IP", true, "סורקים ומקבלים את המדריך למוצר", null, false)!!
        val th = stickerBitmap(link, "חיבור מדפסת רשת לפי כתובת IP", true, "סורקים ומקבלים את המדריך למוצר", null, false, true)!!
        assertEquals(true, th.height > normal.height)
        for (dots in listOf(384, 576)) {
            val d = BtPrint.data(th, dots); val bw = dots / 8; val h = (d[8].toInt() and 255) or ((d[9].toInt() and 255) shl 8)
            // back to a picture, as the printer would put it on paper, with white around it
            val px = IntArray((dots + 40) * (h + 40)) { 0xFFFFFFFF.toInt() }
            for (y in 0 until h) for (x in 0 until dots) if (d[10 + y * bw + (x shr 3)].toInt() and (0x80 shr (x and 7)) != 0) px[(y + 20) * (dots + 40) + x + 20] = 0xFF000000.toInt()
            val read = com.google.zxing.qrcode.QRCodeReader().decode(com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(com.google.zxing.RGBLuminanceSource(dots + 40, h + 40, px))),
                mapOf(com.google.zxing.DecodeHintType.TRY_HARDER to true))
            assertEquals(link, read.text)
            File("/tmp/kohai-shots/shots").mkdirs()
            android.graphics.Bitmap.createBitmap(px, dots + 40, h + 40, android.graphics.Bitmap.Config.ARGB_8888).let { b -> File("/tmp/kohai-shots/shots/app-thermal-$dots.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        }
    }

    /* The PDF itself is written by Android (PrintedPdfDocument), which this test runner does not have; what is checked here
       is where and how big the app puts the sticker on the page it is given. */
    @Test fun theStickerSitsOnThePrintedPageAtTheWidthAskedFor() {
        val s = stickerBitmap("https://kohai.example/?page=post&id=g1", "Printer by IP", false, "Scan to open the product guide", null, false)!!
        val a4 = android.graphics.RectF(0f, 0f, 595f, 842f)
        val at = stickerPlace(a4, s.width, s.height, 50)
        assertEquals(50 * 72f / 25.4f, at.width(), .5f)                      // 50 mm in points
        assertEquals(s.height.toFloat() / s.width, at.height() / at.width(), .01f)
        assertEquals(595f / 2, at.centerX(), .5f); assertEquals(0f, at.top, .01f)
        // a 40 mm label roll: the sticker shrinks to the label and stays inside it
        val roll = android.graphics.RectF(0f, 0f, 40 * 72f / 25.4f, 60 * 72f / 25.4f)
        val small = stickerPlace(roll, s.width, s.height, 50)
        assertEquals(true, small.left >= 0f && small.right <= roll.right + .01f && small.bottom <= roll.bottom + .01f)
        // a short label: the height is what limits it
        val short = stickerPlace(android.graphics.RectF(0f, 0f, 200f, 100f), s.width, s.height, 50)
        assertEquals(100f, short.height(), .5f)
    }
}

private fun SemanticsNodeInteraction.performTextReplacementCompat(t: String) = performTextReplacement(t)

/** Quick taps on several switches:
 *  three switches of My settings tapped one after another without waiting,
 *  then one of them tapped back. Each shows its new state at once, and the server keeps the last state of every one. */
@RunWith(RobolectricTestRunner::class)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class QuickSwitches {
    @get:Rule val rule = createComposeRule()
    @Test fun threeQuickTapsAndOneBackAreAllKept() {
        Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "eli").put("password", FlowEnv.pw).put("remember", true)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); Repo.refresh(); T.follow("he")
        val st = AppState()
        rule.setContent { KohaiTheme("material", "light") { PageBody(st, "mine") } }
        rule.waitForIdle()
        fun notif() = Net.get("/api/state").json!!.getJSONObject("D").getJSONArray("users").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
            .first { it.optString("username") == "eli" }.optJSONObject("notif") ?: JSONObject()
        val switches = rule.onAllNodes(androidx.compose.ui.test.isToggleable())
        assertEquals(true, switches.fetchSemanticsNodes().size >= 3)
        // all on at the start (the defaults). Four taps inside ONE frame, the way a quick finger lands them on a phone:
        // three off, then the second back on. performClick waits for the screen to settle after each tap, so it never
        // showed the fault; pressing the nodes' own click actions in one go does
        val clicks = (0 until 3).map { switches[it].fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action }
        rule.runOnUiThread { clicks[0]?.invoke(); clicks[1]?.invoke(); clicks[2]?.invoke() }
        // the same switch twice cannot land in one frame (a finger needs more than 16 ms): the second one back on comes
        // in the next frame, still long before any answer of the server
        rule.mainClock.advanceTimeByFrame()
        switches[1].fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action.let { c -> rule.runOnUiThread { c?.invoke() } }
        rule.mainClock.advanceTimeByFrame(); rule.waitForIdle()
        switches[0].assertIsOff(); switches[2].assertIsOff()
        switches[1].assertIsOn()
        var n = JSONObject()
        repeat(80) { n = notif(); if (n.optInt("newtag", 0) == 1 && n.optInt("comment", 1) == 0 && n.optInt("task", 1) == 0) return@repeat; Thread.sleep(100); rule.waitForIdle() }
        rule.waitForIdle()
        assertEquals("the server kept: $n", 0, n.optInt("comment", 1)); assertEquals(0, n.optInt("answer", 1)); assertEquals(0, n.optInt("accepted", 1))
        // the order on the screen: [0] my posts (comment, answer, accepted), [1] new posts with my tags, [2] tasks
        assertEquals("the server kept: $n", 1, n.optInt("newtag", 0))   // off, then back on
        assertEquals("the server kept: $n", 0, n.optInt("task", 1))
        // and the screen after every answer came: the same three states
        switches[0].assertIsOff(); switches[1].assertIsOn(); switches[2].assertIsOff()
    }

    /** The same quick taps on the organization's settings: a look, the two-step choice and the sign-in QR switch, one
     *  after another without waiting. Each is kept on the screen, and the server keeps all three. */
    @Test fun threeQuickChoicesInTheOrganizationSettingsAreAllKept() {
        Connect.use(FlowEnv.server, FlowEnv.fp); Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", "admin").put("password", FlowEnv.pw).put("remember", true)).code)
        Repo.init(KohaiApp.ctx); Repo.signOut(); Repo.refresh(); T.follow("he")
        fun org() = Net.get("/api/state").json!!.getJSONObject("D").getJSONObject("org")
        val o0 = org()
        val look = if (o0.optString("theme", "material") == "fluent") "Nothing" else "Fluent"
        val qr0 = o0.optInt("loginQr")
        val st = AppState()
        rule.setContent { KohaiTheme("material", "light") { PageBody(st, "settings") } }
        rule.waitForIdle()
        // three choices inside ONE frame, as a quick finger lands them
        fun act(n: SemanticsNodeInteraction) = n.performScrollTo().fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action
        val a1 = act(rule.onNodeWithText(look)); val a2 = act(rule.onNodeWithText(T["set.mfa.user"])); val a3 = act(rule.onAllNodes(androidx.compose.ui.test.isToggleable())[0])
        rule.runOnUiThread { a1?.invoke(); a2?.invoke(); a3?.invoke() }
        rule.mainClock.advanceTimeByFrame(); rule.waitForIdle()
        var o = JSONObject()
        repeat(80) { o = org(); if (o.optString("theme") == look.lowercase() && o.optString("mfa") == "user" && o.optInt("loginQr") != qr0) return@repeat; Thread.sleep(100); rule.waitForIdle() }
        assertEquals("the server kept: $o", look.lowercase(), o.optString("theme"))
        assertEquals("the server kept: $o", "user", o.optString("mfa"))
        assertEquals("the server kept: $o", 1 - qr0, o.optInt("loginQr"))
        // and the screen after a fresh read: the same three
        Repo.refresh(true); rule.runOnIdle { st.changed() }; rule.waitForIdle()
        assertEquals(look.lowercase(), Repo.D.getJSONObject("org").optString("theme")); assertEquals(1 - qr0, Repo.D.getJSONObject("org").optInt("loginQr"))
        // the organization as it was: two-step sign-in left to each person adds a switch to everyone's own settings,
        // and the other test of this class counts the switches there
        Repo.saveKey("org", JSONObject(o0.toString()))
    }
}
