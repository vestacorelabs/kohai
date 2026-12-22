package org.vestacorelabs.kohai

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LiveHelp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/*
 * The same by-meaning features the site has (app/semidx.py on the server): posts by meaning under
 * the search results, related posts under a post, and while writing the posts that may already say it, or answer the
 * question, with the category that fits. Shown only when the server has the model.
 */
object Sem {
    @Volatile private var on: Boolean? = null
    private val search = HashMap<String, List<String>>()
    private val related = HashMap<String, List<String>>()

    private fun ids(a: JSONArray?): List<String> = a?.let { x -> (0 until x.length()).mapNotNull { x.optJSONArray(it)?.optString(0) } } ?: emptyList()

    suspend fun isOn(): Boolean = on ?: withContext(Dispatchers.IO) {
        (try { Net.get("/api/sem/status").json?.optBoolean("on") == true } catch (e: Exception) { false }).also { on = it } }

    suspend fun search(q: String): List<String> = search[q] ?: if (!isOn()) emptyList() else withContext(Dispatchers.IO) {
        ids(try { Net.get("/api/sem/search?q=" + java.net.URLEncoder.encode(q, "UTF-8")).json?.optJSONArray("res") } catch (e: Exception) { null }) }.also { search[q] = it }

    /** A post opened from a search: the server remembers it for that search, so the next person finds it (any field, no word list). */
    fun picked(q: String, pid: String) { if (q.trim().length >= 2) Thread { try { Net.post("/api/sem/picked", org.json.JSONObject().put("q", q.trim()).put("pid", pid)) } catch (_: Exception) {} }.start() }

    suspend fun related(pid: String): List<String> = related[pid] ?: if (!isOn()) emptyList() else withContext(Dispatchers.IO) {
        ids(try { Net.get("/api/sem/related/" + java.net.URLEncoder.encode(pid, "UTF-8")).json?.optJSONArray("res") } catch (e: Exception) { null }) }.also { related[pid] = it }

    /** -> (posts, category) */
    suspend fun similar(title: String, body: String): Pair<List<String>, String?> = if (!isOn()) emptyList<String>() to null else withContext(Dispatchers.IO) {
        val j = try { Net.post("/api/sem/similar", JSONObject().put("title", title).put("body", body.take(1500))).json } catch (e: Exception) { null }
        ids(j?.optJSONArray("res")) to j?.optString("cat")?.takeIf { it.isNotEmpty() && it != "null" }
    }

    fun forget() { on = null; search.clear(); related.clear() }
}

@Composable
private fun SemRows(ids: List<String>, open: (String) -> Unit) {
    val k = LocalLook.current
    ids.mapNotNull { Repo.post(it) }.forEachIndexed { i, p ->
        if (i > 0) HorizontalDivider(color = k.line)
        Row(Modifier.fillMaxWidth().clickable { open(p.optString("id")) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(typeIcon(p.optString("type")), null, tint = k.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(p.optString("title"), style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(T["type." + p.optString("type")], style = MaterialTheme.typography.bodySmall, color = k.muted)
            }
        }
    }
}

/** Under the search results: posts by meaning that the words did not find. */
@Composable
fun SemSearch(q: String, shown: Set<String>, open: (String) -> Unit) {
    var res by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(q) { res = emptyList(); if (q.trim().length >= 2) { delay(400); res = Sem.search(q.trim()) } }
    val rows = res.filter { it !in shown && Repo.post(it) != null }
    if (rows.isEmpty()) return
    Panel {
        PanelTitle(T["s.sem.byMeaning"], Icons.Outlined.AutoAwesome)
        Text(T["s.sem.byMeaningH"], style = MaterialTheme.typography.bodySmall, color = LocalLook.current.muted)
        SemRows(rows, open)
    }
}

/** Under a post: the posts closest to it. */
@Composable
fun SemRelated(pid: String, open: (String) -> Unit) {
    var res by remember(pid) { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(pid) { res = Sem.related(pid) }
    val rows = res.filter { Repo.post(it) != null }
    if (rows.isEmpty()) return
    Panel { PanelTitle(T["s.sem.rel"], Icons.Outlined.Hub); SemRows(rows, open) }
}

/** While writing: what may already say it (for a question: what may answer it), and the category that fits. */
@Composable
fun SemSimilar(title: String, body: String, question: Boolean, cat: String, pickCat: (String) -> Unit, type: String = "", open: (String) -> Unit) {
    val k = LocalLook.current
    var res by remember { mutableStateOf<List<String>>(emptyList()) }
    var sug by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(title, body.take(400)) {
        if (title.trim().length < 4) { res = emptyList(); sug = null; return@LaunchedEffect }
        delay(800); val (r, c) = Sem.similar(title.trim(), body); res = r; sug = c
    }
    val rows = res.filter { Repo.post(it) != null }
    val c = sug?.takeIf { cat.isEmpty() }?.let { id -> Repo.list("cats").firstOrNull { it.optString("id") == id } }
    if (rows.isNotEmpty()) Panel(tone = k.surface2) {
        // each kind says it in its own words, as on the site
        val kk = if (question) "s.sem.ans" else when (type) { "guide" -> "s.sem.dupG"; "issue" -> "s.sem.dupI"; "file" -> "s.sem.dupF"; else -> "s.sem.dup" }
        PanelTitle(T[kk], if (question) Icons.Outlined.LiveHelp else Icons.Outlined.ContentCopy)
        Text(T[kk + "H"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        SemRows(rows, open)
    }
    if (c != null) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(catIcon(c.optString("icon")), null, tint = k.primary)
        Text(T["s.sem.cat", "x" to Repo.name(c, T.lang)], style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
        TextButton({ pickCat(c.optString("id")) }) { Text(T["s.sem.catUse"]) }
    }
}
