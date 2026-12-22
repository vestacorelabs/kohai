package org.vestacorelabs.kohai

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The app's content check on a list of texts, written out so it can be put next to the site's scan() on the same
 * texts (tools/shots/check_table.py does both and compares). -PcheckTexts=FILE (a JSON list), -PcheckOut=FILE.
 * The state is state_admin.json of an organization's server, as for the pictures.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = ShotApp::class, sdk = [34])
class CheckTable {
    @Test fun table() {
        val src = System.getProperty("checkTexts") ?: return
        val ctx = KohaiApp.ctx
        val work = File(System.getProperty("shotsDir") ?: "/tmp/kohai-shots/shots").parentFile
        val j = JSONObject(File(work, "state_admin.json").readText())
        val me = j.getJSONObject("D").getJSONArray("users").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.first { it.optString("username") == "admin" }.optString("id")
        File(File(ctx.filesDir, "kohai").apply { mkdirs() }, "state.json").writeText(JSONObject().put("data", j.getJSONObject("D")).put("v", j.optInt("v")).put("me", me).put("kind", "org").toString())
        Repo.init(ctx); T.lang = "he"
        // the app keeps its data encrypted, so a plain file is not read any more: the data is put in directly
        fun put(name: String, value: Any) { val f = Repo::class.java.getDeclaredField(name); f.isAccessible = true; f.set(Repo, value) }
        put("data", j.getJSONObject("D")); put("me", me); check(Repo.units().isNotEmpty())
        val texts = JSONArray(File(src).readText()); val out = JSONArray()
        for (i in 0 until texts.length()) {
            val row = JSONArray()
            for (pub in listOf(false, true)) row.put(JSONArray(Check.scan(texts.getString(i), pub).map { h ->
                h.level + " " + h.key + " " + JSONArray(h.vars.keys.sorted().map { JSONArray(listOf(it, h.vars[it])) }).toString() }))
            out.put(row)
        }
        File(System.getProperty("checkOut") ?: "/tmp/check-app.json").writeText(out.toString())
    }
}
