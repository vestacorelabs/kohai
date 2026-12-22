package org.vestacorelabs.kohai

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onFirst
import kotlinx.coroutines.launch
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The app opens with one picture, not two.
 * The first screen is chosen before the first frame, as MainActivity.onCreate
 * does, so the frame right after the start and the frame a tenth of a second later are the same picture. The second
 * test is the control: with the screen chosen after the first frame (how it was), the two frames differ.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class StartTest {
    @get:Rule val rule = createComposeRule()
    private var last: AppState? = null

    private fun frames(chooseFirst: Boolean): Pair<List<String>, List<String>> {
        // a phone that was already used: a server is saved and someone is signed in (the state of state_admin.json)
        val ctx = KohaiApp.ctx
        val work = java.io.File(System.getProperty("shotsDir") ?: "/tmp/kohai-shots/shots").parentFile
        val j = org.json.JSONObject(java.io.File(work, "state_admin.json").readText())
        val me = j.getJSONObject("D").getJSONArray("users").let { u -> (0 until u.length()).map { u.getJSONObject(it) } }.first { it.optString("username") == "admin" }.optString("id")
        java.io.File(java.io.File(ctx.filesDir, "kohai").apply { mkdirs() }, "state.json").writeText(org.json.JSONObject().put("D", j.getJSONObject("D")).put("v", j.optInt("v")).put("me", me).put("kind", "org").toString())
        Connect.use("https://127.0.0.1:8613", "")
        Repo.init(ctx); T.lang = "en"
        // the app keeps its data encrypted, so a plain file is not read any more: the data is put in directly
        for ((n, x) in listOf<Pair<String, Any>>("data" to j.getJSONObject("D"), "me" to me, "kind" to "org")) Repo::class.java.getDeclaredField(n).let { it.isAccessible = true; it.set(Repo, x) }
        assertEquals(true, Repo.signedIn); assertEquals(false, Net.base.isEmpty())
        val st = AppState(); last = st
        if (chooseFirst) st.reset(if (Net.base.isEmpty()) Screen.Server else if (Repo.signedIn) Screen.Main() else Screen.Login)
        rule.mainClock.autoAdvance = false
        rule.setContent { KohaiTheme("material", "light") { Surface(Modifier.fillMaxSize(), color = Color.White) { KohaiRoot(st) } } }
        // what the screen says: the texts of every node, as the screen-reader sees them
        fun shot(): List<String> {
            val out = ArrayList<String>()
            fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
                n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.forEach { t -> out.add(t.text) }
                n.children.forEach(::walk) }
            rule.onAllNodes(androidx.compose.ui.test.isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach(::walk)
            println("FRAME " + out.take(6)); return out
        }
        rule.mainClock.advanceTimeByFrame(); rule.mainClock.advanceTimeByFrame(); rule.mainClock.advanceTimeByFrame()
        val a = shot()
        rule.mainClock.advanceTimeBy(100)
        val b = shot()
        return a to b
    }

    /** Signed in: the very first frame is already the home page, and it is the same a moment later. */
    @Test fun theFirstScreenIsDrawnOnce() {
        val (a, b) = frames(true)
        assertEquals("the first frame is not the home page: $a", true, a.contains(T["s.r10.forYou"]) || a.any { it.contains("posts") })
        assertEquals("the picture changed right after the start", a, b)
    }

    /** The control, the way it was: the first frames are the "Connect to a server" screen of a signed-in phone, and
     *  the home page comes only after them, with the screens' animation. That is the double drawing that was reported. */
    @Test fun control_chosenAfterTheFirstFrameTheServerScreenComesFirst() {
        val (a, _) = frames(false)
        assertEquals("the control did not see the wrong first screen: $a", true, a.contains(T["srv.title"]) || a.any { it.contains("Connect to a server") })
    }

    /** A tab or a menu page changes inside the same frame.
     *  In the middle of the change there is one top bar, not two whole
     *  frames fading into each other: the brand in the top bar is counted 80 ms into the change. */
    @Test fun aMenuPageOpensInsideTheSameFrame() {
        frames(true)
        val st = last!!
        // the menu button of the top bar: one per frame on the screen
        fun bars(): Int = rule.onAllNodes(androidx.compose.ui.test.hasContentDescription(T["menu"]), useUnmergedTree = true).fetchSemanticsNodes().size
        val before = bars()
        rule.runOnUiThread { st.tab("p:settings") }
        val seen = ArrayList<Int>()
        repeat(8) { rule.mainClock.advanceTimeBy(32); seen.add(bars()) }
        val middle = seen.max()
        println("BARS steps $seen")
        rule.mainClock.advanceTimeBy(600)
        println("BARS before $before middle $middle after ${bars()}")
        assertEquals("two frames during the change", before, middle)
    }

    /** A page chosen in the side menu: the old page is gone in the first frame (no fade through the dark background
     *  under the closing menu), the menu is still there over the new page, and then it slides away (a screen recording
     *: a flicker between the tap and the page coming up). */
    @Test fun aPageFromTheMenuReplacesTheOldOneAtOnceUnderTheMenu() {
        frames(true)
        val st = last!!
        fun texts(): Set<String> = rule.onAllNodes(androidx.compose.ui.test.hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { n -> n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.map { it.text } ?: emptyList() }.filter { it.length > 3 }.toSet()
        rule.mainClock.advanceTimeBy(600); val home = texts()
        rule.runOnUiThread { st.ui?.launch { st.drawer.snapTo(androidx.compose.material3.DrawerValue.Open) } }; rule.mainClock.advanceTimeBy(300)
        val withMenu = texts()
        val target = T["side.learn"]
        val items = rule.onAllNodes(androidx.compose.ui.test.hasText(target).and(androidx.compose.ui.test.hasClickAction()))
        println("MENU items ${items.fetchSemanticsNodes().size} drawer ${st.drawer.isOpen}")
        items.onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.mainClock.advanceTimeByFrame(); rule.mainClock.advanceTimeByFrame()
        val first = texts(); val menuOpen = st.drawer.isOpen
        rule.mainClock.advanceTimeBy(1200)
        val settled = texts()
        val homeOnly = home - settled - (withMenu - home)
        val leftover = homeOnly.intersect(first)
        println("MENU homeOnly ${homeOnly.size} leftover $leftover menuOpenAtFirst $menuOpen closedAfter ${!st.drawer.isOpen}")
        assertEquals("the old page under the menu in the first frames", emptySet<String>(), leftover)
        org.junit.Assert.assertTrue("the menu still covers the change", menuOpen)
        org.junit.Assert.assertFalse("the menu closed after", st.drawer.isOpen)
    }
}
