package labs.vestacore.kohai

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The two accounts of one person (Twin.kt) against two live servers, an organization (-PshotsServer) and a public network
 * (-PshotsPub, its fingerprint in fp_pub.txt next to fp.txt): linking, moving both ways, and that nothing of one account
 * reaches the other. The test writes the public server's address in the organization's settings itself.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class TwinTest {
    @get:Rule val rule = createComposeRule()
    private val pub = System.getProperty("shotsPub").orEmpty()
    private val st = AppState()

    private fun login(user: String): Res = Net.post("/api/auth/login", JSONObject().put("username", user).put("password", FlowEnv.pw).put("remember", true))
    /** What the sign-in screen does after the server said yes (LoginScreen.done). */
    private fun signIn(user: String) {
        assertEquals(200, login(user).code)
        val w = Net.get("/api/me").json!!
        Repo.signOut(); Repo.setMe(w.getString("me"), w.optString("kind", "org")); assertEquals(200, Repo.refresh().code); st.afterSignIn()
    }
    /** Runs a step of the app off this thread, which keeps the main looper going, and closes a message it waits on. */
    private fun <T> run(f: suspend () -> T): T {
        var out: Result<T>? = null
        val th = Thread { out = runCatching { runBlocking { f() } } }.apply { start() }
        repeat(300) { if (!th.isAlive) return@repeat; Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper()
            st.snack.currentSnackbarData?.let { println("MESSAGE " + it.visuals.message); it.dismiss() } }
        assertEquals("the step did not end", false, th.isAlive)
        return out!!.getOrThrow()
    }
    private fun waitFor(what: () -> Boolean): Boolean { repeat(80) { if (what()) return true; Thread.sleep(100); rule.waitForIdle() }; return what() }
    private fun texts(): List<String> { val out = ArrayList<String>()
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) { n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.forEach { out.add(it.text) }; n.children.forEach(::walk) }
        rule.onAllNodes(androidx.compose.ui.test.isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach(::walk); return out }

    @Before fun start() {
        Assume.assumeTrue(pub.isNotEmpty())
        T.lang = "en"
        Repo.init(KohaiApp.ctx); Connect.use(FlowEnv.server, FlowEnv.fp); Twin.forget(); Net.forgetSession(); Repo.signOut()
        Net.accept(authority(android.net.Uri.parse(pub)), File(File(System.getProperty("shotsDir") ?: "/tmp/kohai-shots/shots").parentFile, "fp_pub.txt").readText().trim())
        assertEquals(200, login("admin").code); assertEquals(200, Repo.refresh().code)
        Repo.copyObj("org").put("pubUrl", pub).put("mfa", "user").let { assertEquals(200, Repo.saveKey("org", it).code) }
        Net.forgetSession(); Repo.signOut()
    }

    private fun link() {
        signIn("dana"); assertTrue(Twin.offered(st)); assertNull(Twin.org)
        run { st.goPublic(link = true) }
        assertEquals(pub, Net.base); assertEquals(false, Repo.signedIn); assertEquals(Screen.Login, st.top); assertEquals("", Prefs(KohaiApp.ctx).cookie)
        signIn("yossi"); assertEquals(true, Repo.isPublic); assertEquals(true, st.linkAsk)
        assertNull(run { st.finishLink() }); st.linkAsk = false
    }

    @Test fun linkingGoesThereAndBackAndTheSwitchNeedsNoPassword() {
        link()
        assertEquals(FlowEnv.server, Net.base); assertEquals("dana", Repo.meUser()?.optString("username"))
        assertEquals("Yossi Cohen", Repo.meUser()?.optJSONObject("pub")?.optString("name"))
        val orgPosts = Repo.list("extra").map { it.optString("id") + it.optString("unit") }.toSet()
        repeat(3) {
            run { st.goPublic(link = false) }
            assertEquals(pub, Net.base); assertEquals("yossi", Repo.meUser()?.optString("username")); assertEquals(true, Repo.isPublic); assertEquals(false, st.linkAsk)
            assertTrue(Repo.meUser()?.optJSONObject("orglink") != null); assertEquals(0, Repo.list("units").size)
            run { st.goOrg() }
            assertEquals(FlowEnv.server, Net.base); assertEquals("dana", Repo.meUser()?.optString("username")); assertEquals(false, Repo.isPublic)
            assertEquals(orgPosts, Repo.list("extra").map { it.optString("id") + it.optString("unit") }.toSet()); assertEquals(200, Net.get("/api/state").code)
        }
        run { st.unlink() }
        assertNull(Repo.meUser()?.optJSONObject("pub"))
    }

    @Test fun whatWaitsInOneAccountNeverGoesToTheOther() {
        link()
        val p = Repo.build(Repo.Draft("question", "org only: the safe is behind the door", "text", "", "org", null))
        Repo.queue(p, "")
        run { st.goPublic(link = false) }
        assertEquals(0, Repo.pending()); Repo.flush()
        val there = { Net.get("/api/state").json!!.getJSONObject("D").getJSONArray("extra").toString() }
        assertEquals(false, there().contains("safe is behind"))
        run { st.goOrg() }   // the sync on arrival sends what waited
        assertEquals(0, Repo.pending()); assertEquals(true, there().contains("safe is behind"))
        // saves on their way while the person moves: they reach the organization or nothing, never the public account
        val role0 = "Cabling installer"
        for (i in 1..6) {
            val ths = (1..5).map { n -> Thread { runBlocking { st.io { Repo.setMine("role", "ORG-$i-$n"); Repo.saveKey("marks", JSONObject().put("ORG$i$n", true)); Net.post("/api/notes/read", JSONObject().put("ids", JSONArray().put("ORG$i$n"))) } } } }
            ths.forEach { it.start() }; Thread.sleep(15L * i)
            run { st.goPublic(link = false) }; ths.forEach { it.join() }
            Repo.refresh(true)
            assertEquals(role0, Repo.meUser()?.optString("role")); assertEquals(false, Repo.D.optJSONObject("marks").toString().contains("ORG"))
            run { st.goOrg() }; assertEquals("dana", Repo.meUser()?.optString("username"))
        }
    }

    @Test fun someoneElseOnTheSamePhoneDoesNotGetThePublicAccount() {
        link()
        Repo.signOut(); Net.forgetSession()   // the session ended, without "Sign out"
        signIn("yossi"); assertEquals(false, Twin.isServer(pub))
        run { st.goPublic(link = false) }
        assertEquals(false, Repo.signedIn); assertEquals("", Prefs(KohaiApp.ctx).cookie)
        run { st.goOrg() }; assertEquals("yossi", Repo.meUser()?.optString("username"))
    }

    @Test fun signingOutOfTheOrganizationEndsThePublicSessionToo() {
        link()
        run { st.goPublic(link = false) }; val c = Prefs(KohaiApp.ctx).cookie; run { st.goOrg() }
        fun code(): Int { val u = java.net.URL("$pub/api/state").openConnection() as javax.net.ssl.HttpsURLConnection
            val any = object : javax.net.ssl.X509TrustManager { override fun checkClientTrusted(a: Array<java.security.cert.X509Certificate>, b: String) {}; override fun checkServerTrusted(a: Array<java.security.cert.X509Certificate>, b: String) {}; override fun getAcceptedIssuers() = arrayOf<java.security.cert.X509Certificate>() }
            u.sslSocketFactory = Net.tls(any); u.hostnameVerifier = javax.net.ssl.HostnameVerifier { _, _ -> true }; u.setRequestProperty("Cookie", c); return u.responseCode }
        assertEquals(200, code())
        Twin.forget(); assertTrue(waitFor { code() == 401 })
    }

    @Test fun linksAndStickersOfTheOtherAccountOpenInIt() {
        link(); run { st.goPublic(link = false) }
        val home = android.net.Uri.parse(FlowEnv.server)
        val a = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("kohai://${authority(home)}/?p=g1"))).create().get()
        repeat(60) { if (Net.base != FlowEnv.server || Repo.meUser()?.optString("username") != "dana") { Thread.sleep(100); org.robolectric.shadows.ShadowLooper.idleMainLooper() } }
        assertEquals(FlowEnv.server, Net.base); assertEquals("dana", Repo.meUser()?.optString("username"))
        assertEquals(true, Twin.isServer(pub)); a.finish()
    }

    @Test fun aPostAndAnAnswerWithoutAName() {
        Connect.use(pub, null); Net.forgetSession(); signIn("yossi")
        Repo.build(Repo.Draft("question", "With my name", "b", "it", "public", null)).let { assertEquals(200, Repo.publish(it, "it").code) }
        rule.setContent { KohaiTheme("material", "light") { NewPostScreen(st) } }
        rule.waitForIdle()
        rule.onNodeWithText(T["type.question"]).performClick()
        rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[0].performTextReplacement("No name on this one")
        rule.onNodeWithText(T["s.new.anon"]).performScrollTo().performClick(); rule.waitForIdle()
        assertTrue(texts().toString(), texts().contains(T["s.new.shownAs"] + " " + T["pv.anonName"]))
        rule.onAllNodesWithText(T["s.r10.pub.question"]).let { it[it.fetchSemanticsNodes().size - 1] }.performScrollTo().performClick()
        assertTrue(waitFor { Net.get("/api/state").json!!.toString().contains("No name on this one") })
        assertEquals(200, Repo.setMineObj("priv", JSONObject().put("name", "full").put("anon", 1)).code)
        assertEquals(200, Repo.answer("q1", "an answer without a name", "en").code)
        // what another member's phone gets
        Net.forgetSession(); signIn("eli")
        fun by(t: String) = Repo.list("extra").first { it.optString("title") == t }
        assertEquals("Yossi Cohen", Repo.byOf(by("With my name")))
        assertEquals(T["pv.anonName"], Repo.byOf(by("No name on this one"))); assertEquals("", Repo.whoLine(by("No name on this one")))
        assertEquals(false, by("No name on this one").toString().contains("Yossi"))
        val ans = Repo.answers("q1").first { it.optString("text").contains("without a name") }
        assertEquals(T["pv.anonName"], Repo.byOf(ans)); assertEquals(false, ans.toString().contains("Yossi"))
    }

    @Test fun theTrashIsListedAndGivesBack() {
        signIn("admin")
        val p = Repo.posts().first()
        assertEquals(200, Repo.edit(listOf("trash")) { x -> x.getJSONObject("trash").put(p.optString("id"), JSONObject().put("by", Repo.meUser()?.optString("display")).put("at", System.currentTimeMillis() - 3 * 86_400_000L).put("reason", "old").put("note", "").put("mine", false)) }.code)
        rule.setContent { KohaiTheme("material", "light") { androidx.compose.foundation.layout.Column { OvTrash(st) } } }
        rule.waitForIdle(); println("TRASH " + texts())
        assertTrue(texts().contains(p.optString("title"))); assertTrue(texts().any { it.contains("27") && it.contains(T["s.del.r.old"]) })
        rule.onAllNodesWithText(T["s.del.restore"]).let { it[it.fetchSemanticsNodes().size - 1] }.performClick()   // the oldest is last; other tests may have left posts here
        assertTrue(waitFor { Net.get("/api/state").json!!.getJSONObject("D").optJSONObject("trash")?.has(p.optString("id")) != true })
        rule.waitForIdle(); assertEquals(false, texts().contains(p.optString("title")))
    }

    private fun totp(secret: String, step: Long): String {
        val bits = secret.uppercase().filter { it in "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567" }.map { "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".indexOf(it).toString(2).padStart(5, '0') }.joinToString("")
        val key = bits.chunked(8).filter { it.length == 8 }.map { it.toInt(2).toByte() }.toByteArray()
        val m = javax.crypto.Mac.getInstance("HmacSHA1").apply { init(javax.crypto.spec.SecretKeySpec(key, "HmacSHA1")) }.doFinal(java.nio.ByteBuffer.allocate(8).putLong(step).array())
        val o = m.last().toInt() and 15
        return ((java.nio.ByteBuffer.wrap(m, o, 4).int and 0x7fffffff) % 1_000_000).toString().padStart(6, '0')
    }

    @Test fun theDeviceIsRememberedAndAMailThatDidNotGoOutIsSaid() {
        signIn("eli")
        val s = Net.post("/api/me/totp/begin").json!!.getString("secret"); val now = System.currentTimeMillis() / 30_000
        assertEquals(200, Net.post("/api/me/totp/confirm", JSONObject().put("code", totp(s, now))).code)
        Net.leaveSession(); Repo.signOut()
        val tk = login("eli").json!!; assertEquals(true, tk.optBoolean("mfa"))
        assertEquals(200, Net.post("/api/auth/mfa", JSONObject().put("ticket", tk.getString("ticket")).put("code", totp(s, now + 1)).put("keep", true).put("remember", true)).code)
        Net.post("/api/auth/logout"); Net.leaveSession()
        assertEquals(1, Prefs(KohaiApp.ctx).cookie.split("; ").size); assertEquals(401, Net.get("/api/state").code)
        assertEquals(true, login("eli").json!!.optBoolean("ok"))   // no code this time
        Net.leaveSession(); assertEquals(true, login("noa").json!!.optBoolean("ok") || login("noa").json!!.optBoolean("mfa"))
        Net.forgetSession(); assertEquals(true, login("eli").json!!.optBoolean("mfa"))
        // the code by email, with a mail server that does not answer
        Net.forgetSession(); signIn("noa"); assertEquals(200, Repo.setMineInt("mfa", 1).code); Net.forgetSession(); Repo.signOut()
        rule.setContent { KohaiTheme("material", "light") { LoginScreen(st) } }; rule.waitForIdle()
        val f = rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())
        f[0].performTextReplacement("noa"); f[1].performTextReplacement(FlowEnv.pw)
        rule.onNode(androidx.compose.ui.test.hasText(T["login.go"]) and androidx.compose.ui.test.hasClickAction()).performScrollTo().performClick()
        assertTrue(waitFor { texts().contains(T["s.mfa.remember"]) })
        assertTrue(texts().toString(), waitFor { rule.mainClock.advanceTimeBy(500); texts().contains(T["s.mfa.noSend"]) })
    }
}
