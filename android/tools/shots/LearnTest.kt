package labs.vestacore.kohai

import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The active guide, the mentor's page and the skills (Mentor.kt), pressed as a person does, against a live server with the demo data. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class LearnTest {
    @get:Rule val rule = createComposeRule()
    private var st by mutableStateOf(AppState())

    private fun signIn(user: String) {
        Repo.init(KohaiApp.ctx)
        Net.forgetSession()
        assertEquals(200, Net.post("/api/auth/login", JSONObject().put("username", user).put("password", FlowEnv.pw).put("remember", true)).code)
        Repo.signOut(); Repo.setMe(Net.get("/api/me").json!!.getString("me"), "org"); assertEquals(200, Repo.refresh(true).code); T.lang = "en"
        st = AppState()
    }
    private fun waitFor(what: () -> Boolean): Boolean { repeat(80) { if (what()) return true; Thread.sleep(100); rule.waitForIdle() }; return what() }
    private fun texts(): List<String> { val out = ArrayList<String>()
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) { n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.forEach { out.add(it.text) }; n.children.forEach(::walk) }
        rule.onAllNodes(androidx.compose.ui.test.isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach(::walk); return out }
    private fun press(t: String) { assertTrue("'$t' is not there: ${texts()}", waitFor { rule.onAllNodes(hasText(t) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() })
        rule.onAllNodes(hasText(t) and hasClickAction())[0].performScrollTo().performClick(); rule.waitForIdle() }
    private fun learn(uid: String) = Net.get("/api/state").json!!.getJSONObject("D").optJSONObject("learn")?.optJSONObject(uid) ?: JSONObject()
    private fun opts(item: String, i: Int) = quizQ(item, i)!!.getJSONObject("o").getJSONArray("en").let { a -> (0 until a.length()).map { a.getString(it) } }

    /** Reads the item as the page asks; `pick` gives the option of each question. Returns how it ended. */
    private fun read(item: String, conf: String, pick: (Int) -> Int): String {
        val n = Repo.D.getJSONObject("quiz").getJSONArray(item).length()
        press(opts(item, 0)[0]); press(T["s.lv.toRead"])
        if (texts().contains(T["s.lv.predQ"])) {
            val steps = Repo.post(Repo.myPath().first { it.optString("id") == item }.optString("ref"))!!.getJSONArray("steps"); val at = steps.length() / 2
            assertEquals("a later step shows before the guess", false, at + 1 < steps.length() && texts().contains(steps.getJSONArray(at + 1).getString(1)))
            press(steps.getJSONArray(at).getString(1)); assertTrue(texts().contains(T["s.lv.predOk"]))
        }
        press(T["s.lv.readDone"])
        for (i in 0 until n) { press(opts(item, i)[pick(i)]); press(T["s.lv.c.$conf"]); press(T["dr.check"]); press(T[if (i < n - 1) "s.lv.nextQ" else "s.lv.finish"]) }
        waitFor { texts().contains(T["s.lv.passed"]) || texts().contains(T["s.lv.notPassed"]) }
        return if (texts().contains(T["s.lv.passed"])) "ok" else "no"
    }

    @Test fun aGuideIsReadActivelyAndTheMentorSeesWhatToCheck() {
        Connect.use(FlowEnv.server, FlowEnv.fp)
        signIn("admin")
        val learner = Repo.list("users").first { it.optString("username") == "noa" }.optString("id"); val mentor = Repo.list("users").first { it.optString("username") == "dana" }.optString("id")
        assertEquals(200, Repo.edit(listOf("onboard", "mentor")) { x -> x.getJSONObject("onboard").put(learner, JSONObject()); x.getJSONObject("mentor").put(learner, mentor) }.code)
        var page by mutableStateOf("onb")
        rule.setContent { KohaiTheme("material", "light") { when { page.startsWith("read:") -> androidx.compose.runtime.key(page) { ReadPage(st, page.split(":")[1]) }
            page == "skills" -> SkillsPage(); page == "teach" -> TeachPage(st); page == "onb" -> OnboardingTab(st) } } }

        // before the first day: the mentor's checklist
        signIn("dana"); rule.waitForIdle()
        val prep = T["s.lv.p.access"]
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).also { l -> for (i in 0..12) { if (texts().contains(prep)) break; try { l.performScrollToIndex(i) } catch (e: Throwable) { break }; rule.waitForIdle() } }
        press(prep); assertTrue(waitFor { learn(learner).optJSONObject("prep")?.has("access") == true })

        // the learner: every answer wrong, and certain
        signIn("noa"); val item = Repo.myPath().first { Repo.hasQuiz(it.optString("id")) && Repo.post(it.optString("ref")) != null }.optString("id")
        val n = Repo.D.getJSONObject("quiz").getJSONArray(item).length()
        val right = (0 until n).map { i -> Net.post("/api/learn/answer", JSONObject().put("item", item).put("i", i).put("pick", 0).put("conf", "guess")).json!!.getInt("right") }
        page = "read:$item:1"; assertEquals("no", read(item, "certain") { i -> (right[i] + 1) % opts(item, i).size })
        assertEquals("", Repo.stateOf(learner, item)); assertEquals(n, learn(learner).getJSONArray("flags").length())

        // the mentor: the mistakes with what was picked, and "We went over it" takes one off
        signIn("dana"); page = "onb"; rule.waitForIdle()
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).also { l -> for (i in 0..12) { if (texts().contains(T["s.lv.m.seen"])) break; try { l.performScrollToIndex(i) } catch (e: Throwable) { break }; rule.waitForIdle() } }
        assertTrue(texts().any { it.startsWith("Picked:") }); assertTrue(texts().contains(T["s.lv.m.miss"]))
        press(T["s.lv.m.seen"]); assertTrue(waitFor { learn(learner).getJSONArray("flags").length() == n - 1 })

        // the learner again, right this time: the item closes
        signIn("noa"); page = "read:$item:2"; assertEquals("ok", read(item, "sure") { right[it] })
        assertEquals("done", Net.get("/api/state").json!!.getJSONObject("D").getJSONObject("onboard").getJSONObject(learner).optString(item))
    }

    @Test fun theFourthStepOfASkillIsKeptAndShown() {
        Connect.use(FlowEnv.server, FlowEnv.fp); signIn("admin")
        val eli = Repo.list("users").first { it.optString("username") == "yossi" }.optString("id"); val mentor = Repo.me
        assertEquals(200, Repo.edit(listOf("onboard", "mentor", "path")) { x -> x.getJSONArray("path").put(JSONObject().put("id", "sgt1").put("kind", "task").put("sign", 1).put("stage", "week").put("he", "החלפת שקע").put("en", "Replacing a socket")); x.getJSONObject("mentor").put(eli, mentor)
            x.getJSONObject("onboard").put(eli, JSONObject()) }.code)
        val sign = Repo.pathOf(eli).first { kindOf(it) == "sign" }
        val id = sign.optString("id")
        assertEquals(200, Repo.edit(listOf("onboard")) { x -> x.getJSONObject("onboard").getJSONObject(eli).put(id, "done") }.code)
        assertEquals(3, skillLevel(eli, id))
        val s = AppState(); val th = Thread { kotlinx.coroutines.runBlocking { s.learnPost("teach", JSONObject().put("uid", eli).put("item", id).put("on", 1)) } }.apply { start() }
        repeat(100) { if (th.isAlive) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper() } }
        assertEquals(4, skillLevel(eli, id))
        signIn("yossi"); rule.setContent { KohaiTheme("material", "light") { SkillsPage() } }; rule.waitForIdle()
        assertTrue(texts().toString(), texts().contains(itemTitle(sign)) && texts().contains(T["s.lv.l.teach"]))
    }

    /** "Motion: reduced": the screens' animations take their length from Motion. */
    @Test fun reducedMotionReachesTheScreens() {
        Motion.reduced = false
        val c = org.robolectric.Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).create(); val a = c.get()
        Motion.attach(a); var got: MotionDurationScale? = null
        a.setContent { got = rememberCoroutineScope().coroutineContext[MotionDurationScale] }
        c.start().resume().visible(); org.robolectric.shadows.ShadowLooper.idleMainLooper(200, java.util.concurrent.TimeUnit.MILLISECONDS)
        assertTrue("the screens do not use Motion: $got", got === Motion)
        assertEquals(1f, Motion.scaleFactor); Motion.reduced = true; assertEquals(0f, Motion.scaleFactor); Motion.reduced = false
    }
}
