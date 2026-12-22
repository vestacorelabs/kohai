package org.vestacorelabs.kohai

import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.performSemanticsAction
import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.json.JSONObject
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

class ShotApp : Application() {
    override fun onCreate() { super.onCreate(); KohaiApp.ctx = this; Net.init(this) }
}

/** Draws app screens from a real /api/state (saved by state.py next to the pictures; the first part of a spec is the name of that file) in every look, light and dark. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class Shots {
    @get:Rule val rule = createComposeRule()

    private fun words(into: MutableSet<String>) {
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
            n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.forEach { if (it.text.isNotBlank()) into.add(it.text.trim()) }
            n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.EditableText)?.let { if (it.text.isNotBlank()) into.add(it.text.trim()) }
            n.children.forEach(::walk)
        }
        rule.onAllNodes(androidx.compose.ui.test.isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach(::walk)
    }

    @Test fun shots() {
        val ctx = KohaiApp.ctx
        val langs = (System.getProperty("shotsLang") ?: "he,en").split(",")
        val looks = (System.getProperty("shotsLooks") ?: "material:light,fluent:dark,nothing:light,liquid:dark").split(",")
        val only = (System.getProperty("shotsOnly") ?: "admin:Main:home").split(",")
        val out = File(System.getProperty("shotsDir") ?: "/tmp/kohai-shots/shots").apply { mkdirs() }
        var look by mutableStateOf("material"); var mode by mutableStateOf("light")
        var screen by mutableStateOf<Screen>(Screen.Main())
        var who by mutableStateOf("")
        val st = AppState()
        rule.setContent {
            // a new key for every picture: what a screen remembers (how far it was scrolled) is dropped between looks.
            // Without it the second look of a screen started where the first one ended, so its "top" picture was its end
            androidx.compose.runtime.key(who) { KohaiTheme(look, mode) {
                val k = LocalLook.current
                Surface(Modifier.fillMaxSize().drawBehind { lookBackground(k) }, color = Color.Transparent, contentColor = k.text) {
                    val dir = if (T.rtl) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides dir) {
                        when (val x = st.top) {
                            Screen.Server -> ServerScreen(st); Screen.Login -> LoginScreen(st)
                            is Screen.Main -> MainScreen(st, x.tab); is Screen.Post -> PostScreen(st, x.id)
                            Screen.New -> NewPostScreen(st); is Screen.Page -> PageScreen(st, x)
                        }
                    }
                }
            } }
        }
        for (spec in only) {
            val parts = spec.split(":")
            val u = parts[0]
            val dir = File(ctx.filesDir, "kohai").apply { mkdirs() }
            val j = JSONObject(File(out.parentFile, "state_$u.json").readText())
            val kind = j.optString("kind", "org"); val un = j.optString("user", u)
            val meId = j.getJSONObject("D").getJSONArray("users").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.first { it.optString("username") == un }.optString("id")
            File(dir, "state.json").writeText(JSONObject().put("D", j.getJSONObject("D")).put("v", j.optInt("v")).put("me", meId).put("kind", kind).toString())
            if (parts.last() == "untoured") j.getJSONObject("D").getJSONArray("users").let { a -> for (i in 0 until a.length()) a.getJSONObject(i).put("toured", 0) }
            File(dir, "state.json").writeText(JSONObject().put("D", j.getJSONObject("D")).put("v", j.optInt("v")).put("me", meId).put("kind", kind).toString())
            Repo.init(ctx)
            // -PshotsServer=https://127.0.0.1:8613 (its fingerprint in fp.txt next to the state files): the app signs in
            // to a live server as the spec's person, so the pages that load from the server (practice, content packs,
            // the log, the emails) are drawn with what the server gives, not with "loading"
            val live = System.getProperty("shotsServer").orEmpty()
            if (live.isNotEmpty()) {
                Connect.use(live, File(out.parentFile, "fp.txt").readText().trim()); Net.forgetSession()
                val r = Net.post("/api/auth/login", JSONObject().put("username", un).put("password", System.getProperty("shotsPass") ?: "Demo-Pass-2026").put("remember", true))
                check(r.code == 200) { "sign-in to $live failed: ${r.code}" }
                Repo.refresh()
            }
            val s: Screen = when (parts[1]) { "Main" -> Screen.Main(parts.getOrElse(2) { "home" }.replace(".", ":")); "Login" -> Screen.Login; "Server" -> Screen.Server
                "Post" -> Screen.Post(parts[2]); "New" -> Screen.New; else -> Screen.Page(parts[2], parts.getOrElse(3) { "" }) }
            for (lang in langs) for (lm in looks) {
                val (l, m) = lm.split(":")
                T.lang = lang; look = l; mode = m; who = spec + lang + lm
                st.look = l; st.theme = m
                st.reset(s)
                rule.waitForIdle()
                Thread.sleep(150); rule.mainClock.advanceTimeBy(600); rule.waitForIdle()
                if (live.isNotEmpty()) repeat(8) { Thread.sleep(250); rule.mainClock.advanceTimeBy(300); rule.waitForIdle() }   // the answers of a live server
                // -PshotsTap="@s.rev.old|@s.bn.change": texts (or @keys of texts) pressed in this order before the picture,
                // so a part that opens on a press (a review, the cover window) can be drawn. A text that is not there is skipped.
                (System.getProperty("shotsTap") ?: "").split("|").filter { it.isNotEmpty() }.forEach { t ->
                    val text = if (t.startsWith("@")) T[t.substring(1)] else t
                    try {
                        val n = rule.onAllNodes(androidx.compose.ui.test.hasText(text, substring = true), useUnmergedTree = false)
                        if (n.fetchSemanticsNodes().isNotEmpty()) { try { n[0].performScrollTo() } catch (e: Throwable) { }; n[0].performClick() }
                    } catch (e: Throwable) { }
                    rule.mainClock.advanceTimeBy(500); rule.waitForIdle()
                }
                val name = spec.replace(":", "_") + "-$lang-$l-$m.png"
                val roots = rule.onAllNodes(androidx.compose.ui.test.isRoot())
                roots[roots.fetchSemanticsNodes().size - 1].captureRoboImage(File(out, name).path)
                val seen = LinkedHashSet<String>(); words(seen)
                if (System.getProperty("shotsEnd") == "1") {
                    // the same screen scrolled to its end, for measure.py (lines under lines, empty room after the last thing)
                    // by the screen's own scroll action, not by a finger: a swipe did nothing in some looks (the third
                    // look of a screen, Nothing dark) and the "end" picture came out the same as the top one
                    // in steps of less than a screen, reading the texts at every stop: a long list only holds the rows
                    // that are on the screen, so the middle of a page was missing from the texts
                    repeat(36) {
                        val sc = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.ScrollBy), useUnmergedTree = true)
                        for (i in 0 until sc.fetchSemanticsNodes().size) try { sc[i].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) { it(0f, 1000f) } } catch (e: Throwable) { }
                        rule.mainClock.advanceTimeBy(300); rule.waitForIdle()
                        words(seen)
                    }
                    Thread.sleep(100); rule.mainClock.advanceTimeBy(600); rule.waitForIdle()
                    roots[roots.fetchSemanticsNodes().size - 1].captureRoboImage(File(out, name.replace(".png", "-end.png")).path)
                    words(seen)
                }
                // every text the screen shows (top and end), one per line: compare.py reads it next to the site's
                File(out, name.replace(".png", ".txt")).writeText(seen.joinToString("\n"))
            }
        }
    }
}
