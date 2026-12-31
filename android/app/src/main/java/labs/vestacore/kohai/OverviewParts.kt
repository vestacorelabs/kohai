package labs.vestacore.kohai

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/* The parts of the site's Overview that the app's page did not have: what waits for handling, what saved the most
   calls, who knows each category best, the people in onboarding, posts by unit, and the posts that wait for a check.
   The rules are the site's (client/overview_block.js: siteOverview, r9ExpertMap, r9Old, r9Waiting). */

private fun orgPosts(): List<JSONObject> = Repo.posts().filter { !it.optBoolean("public") }
private fun one(key: String, n: Int): String = T[if (n == 1) key + "1" else key, "n" to n]
private fun openReviews(): List<JSONObject> = Repo.list("reviews").filter { it.optString("st") == "open" && Repo.post(it.optString("post")) != null && !Repo.trashed(it.optString("post")) }

@Composable
private fun Sub(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = LocalLook.current.muted, modifier = Modifier.padding(bottom = 6.dp))

@Composable
private fun Bar(part: Int, of: Int, modifier: Modifier = Modifier) {
    val k = LocalLook.current
    Box(modifier.width(64.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(k.surface2)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(if (of <= 0) 0f else (part.toFloat() / of).coerceIn(0f, 1f)).background(k.primary)) }
}

/** "Waiting for handling": the first panel of the site's overview. */
@Composable
fun OvAttention(st: AppState) {
    val k = LocalLook.current
    val editsAll = Repo.isAdmin() || Repo.can("edit_all")
    data class R(val icon: ImageVector, val warn: Boolean, val title: String, val sub: String, val label: String = "", val go: (() -> Unit)? = null)
    val rows = ArrayList<R>()
    val ro = if (editsAll) openReviews().size else 0
    if (ro > 0) rows.add(R(Icons.Outlined.FactCheck, true, one("s.r9.attRev", ro), T["s.r9.attRevS"]))
    val year = 365L * 86_400_000; val now = System.currentTimeMillis()
    val old = orgPosts().filter { it.optString("type") == "guide" || it.optString("type") == "issue" }.mapNotNull { p ->
        val at = p.optLong("editedAt").takeIf { it > 0 } ?: Repo.pdate(p).takeIf { it > 0 }?.let { d ->
            java.util.GregorianCalendar(d / 10000, d / 100 % 100 - 1, d % 100).timeInMillis }
        if (at != null && now - at > year) p to at else null }.sortedBy { it.second }.map { it.first }
    if (old.isNotEmpty()) rows.add(R(Icons.Outlined.Update, true, one("s.r9.attOld", old.size), T["s.r9.attOldS", "q" to old[0].optString("title")], T["s.r9.open"]) { st.go(Screen.Post(old[0].optString("id"))) })
    val onb = Repo.D.optJSONObject("onboard")
    val wt = onb?.keys()?.asSequence()?.sumOf { uid -> onb.optJSONObject(uid)?.let { o -> o.keys().asSequence().count { o.optString(it) == "wait" } } ?: 0 } ?: 0
    if (wt > 0) rows.add(R(Icons.Outlined.PendingActions, false, one("s.r9.attTask", wt), T["s.r9.attTaskS"], T["s.side.path"]) { st.tab("onb") })
    val tr = Repo.D.optJSONObject("trash")?.keys()?.asSequence()?.count { id -> Repo.list("extra").any { it.optString("id") == id } } ?: 0
    if (tr > 0 && editsAll) rows.add(R(Icons.Outlined.Delete, true, one("s.r9.attTrash", tr), T["s.r9.attTrashS"]))
    Panel {
        PanelTitle(T["s.r9.att"], Icons.Outlined.NotificationsActive)
        if (rows.isEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, null, tint = k.ok, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(T["s.r9.attNone"], style = MaterialTheme.typography.bodyMedium, color = k.text) }
        rows.forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(if (r.warn) k.warnBg else k.tonal), contentAlignment = Alignment.Center) {
                    Icon(r.icon, null, tint = if (r.warn) k.warn else k.onTonal, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                    Text(r.sub, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted)
                }
                r.go?.let { go -> TextButton(go) { Text(r.label) } }
            }
        }
    }
}

/** "Saved the most calls": the five posts with the most "This solved it", and the total. */
@Composable
fun OvTopSaved(st: AppState) {
    val k = LocalLook.current
    val posts = orgPosts()
    val top = posts.filter { savedN(it) > 0 }.sortedByDescending { savedN(it) }.take(5)
    Panel {
        PanelTitle(T["s.ov.top"], Icons.Outlined.VolunteerActivism)
        Sub(T["s.r9.topH", "n" to posts.sumOf { savedN(it) }])
        if (top.isEmpty()) Text(T["s.r9.topNone"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        top.forEach { p ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).clickable { st.go(Screen.Post(p.optString("id"))) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(typeIcon(p.optString("type")), null, tint = k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(p.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = Side)
                Spacer(Modifier.width(8.dp))
                Text(T["s.p.saved", "n" to savedN(p)], style = MaterialTheme.typography.labelMedium, color = k.muted)
            }
        }
    }
}

/** Who knows each category best, built from posts and answers as the site builds it (r9ExpertMap). */
fun expertCats(): List<Pair<String, List<Pair<String, Double>>>> {
    val m = HashMap<String, HashMap<String, Double>>()
    fun add(cat: String?, who: String, s: Double) {
        if (cat.isNullOrEmpty() || who.isEmpty() || who == "Deleted user" || who == "משתמש שנמחק") return
        val pv = Repo.list("users").firstOrNull { it.optString("display") == who }?.optJSONObject("priv")
        if (pv != null && pv.has("experts") && (pv.optInt("experts", 1) == 0 && !pv.optBoolean("experts"))) return
        val c = m.getOrPut(cat) { HashMap() }; c[who] = (c[who] ?: 0.0) + s
    }
    orgPosts().forEach { p -> if (p.optInt("anon") != 1 && !p.optBoolean("anon")) add(Repo.catOf(p), p.optString("by"), 1 + savedN(p) / 5.0 + maxOf(0, p.optInt("votes")) / 20.0) }
    Repo.D.optJSONObject("answers")?.let { all -> all.keys().forEach { qid ->
        val q = Repo.post(qid); val c = if (q != null && !q.optBoolean("public")) Repo.catOf(q) else null
        Repo.answers(qid).forEach { a -> if (a.optString("by").isNotEmpty() && a.optInt("anon") != 1) add(c, a.optString("by"), if (Repo.D.optJSONObject("accept")?.optString(qid) == a.optString("id")) 2.0 else .5) } } }
    return m.map { (c, ppl) -> c to ppl.entries.sortedByDescending { it.value }.map { it.key to it.value } }.filter { it.second.isNotEmpty() }.sortedByDescending { it.second[0].second }
}

@Composable
fun OvExperts() {
    if (!orgOn("experts")) return
    val k = LocalLook.current
    val ec = expertCats().take(6)
    Panel {
        PanelTitle(T["s.ov.experts"], Icons.Outlined.SupportAgent)
        Sub(T["s.r9.expH"])
        if (ec.isEmpty()) Text(T["s.r9.expNone"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        ec.forEach { (c, ppl) ->
            val cat = Repo.cats().firstOrNull { it.optString("id") == c }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (cat != null) catIcon(cat.optString("icon")) else Icons.Outlined.Category, null, tint = k.muted, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(cat?.let { Repo.name(it, T.lang) } ?: T["s.r9.noCat"], style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text)
                    Text(ppl.take(3).joinToString(" · ") { it.first }, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { ppl.take(3).forEach { Avatar(it.first, 24.dp) } }
            }
        }
    }
}

/** The people in onboarding: how far each one is, and what waits or comes next. */
@Composable
fun OvOnboarding() {
    val k = LocalLook.current
    val onb = Repo.D.optJSONObject("onboard") ?: JSONObject()
    val people = onb.keys().asSequence().mapNotNull { id -> Repo.user(id)?.let { it to id } }.toList()
    Panel {
        PanelTitle(T["s.ov.path"], Icons.Outlined.School)
        Sub(T["s.r9.pathH"])
        if (people.isEmpty()) Text(T["s.r9.pathNone"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        people.forEach { (u, id) ->
            val items = Repo.pathOf(id); if (items.isEmpty()) return@forEach
            val done = items.count { Repo.stateOf(id, it.optString("id")) == "done" }
            val wait = items.count { Repo.stateOf(id, it.optString("id")) == "wait" }
            val next = items.firstOrNull { Repo.stateOf(id, it.optString("id")) != "done" }
            val nx = next?.let { n -> n.optString(T.lang).ifEmpty { n.optString("he") }.ifEmpty { n.optString("en") }.ifEmpty { Repo.post(n.optString("ref"))?.optString("title") ?: "" } } ?: ""
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(u.optString("display"), 30.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(u.optString("display"), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text)
                    val line = if (wait > 0) T["s.r9.wait", "n" to wait] else if (nx.isNotEmpty()) T["s.r9.next", "x" to nx] else ""
                    if (line.isNotEmpty()) Text(line, style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Bar(done, items.size); Spacer(Modifier.width(8.dp))
                Text("$done/${items.size}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.text)
            }
        }
    }
}

/** Posts by unit, with the same bars as the site. */
@Composable
fun OvByUnit() {
    val k = LocalLook.current
    val posts = orgPosts()
    val units = Repo.units().map { it to posts.count { p -> p.optString("unit") == it.optString("id") } }
    if (units.isEmpty()) return
    val mx = maxOf(1, units.maxOf { it.second })
    Panel {
        PanelTitle(T["s.r9.unitT"], Icons.Outlined.Category)
        units.forEach { (u, n) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Repo.name(u, T.lang), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
                Bar(n, mx); Spacer(Modifier.width(8.dp))
                Text("$n", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.primary)
            }
        }
    }
}

/** The trash, for whoever edits everything: what was deleted, by whom, why, how long it stays, and bringing it back. */
@Composable
fun OvTrash(st: AppState) {
    if (!Repo.isAdmin() && !Repo.can("edit_all")) return
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val trash = Repo.D.optJSONObject("trash") ?: return
    val rows = Repo.list("extra").mapNotNull { p -> trash.optJSONObject(p.optString("id"))?.let { p to it } }.sortedByDescending { it.second.optLong("at") }
    if (rows.isEmpty()) return
    var busy by remember { mutableStateOf("") }
    Panel {
        PanelTitle(T["s.del.trashT"], Icons.Outlined.Delete)
        Sub(T["s.del.trashS"])
        rows.forEach { (p, tr) ->
            val id = p.optString("id")
            val left = maxOf(0L, 30 - (System.currentTimeMillis() - tr.optLong("at")) / 86_400_000)
            val why = tr.optString("reason").takeIf { it.isNotEmpty() && it != "null" }?.let { T["s.del.r.$it"] }?.takeIf { !it.startsWith("s.") }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(k.rs)).clickable { st.go(Screen.Post(id)) }) {
                    Text(p.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(T["s.del.row", "n" to isolated(Repo.shownName(tr.optString("by"))), "d" to left] + (why?.let { ", $it" } ?: ""), style = MaterialTheme.typography.bodySmall, color = k.muted)
                }
                TextButton({ busy = id; scope.launch {
                    val r = st.io { Repo.edit(listOf("trash")) { x -> x.getJSONObject("trash").remove(id) } }.getOrNull(); busy = ""; st.changed()
                    st.snack.showSnackbar(if (r?.ok == true) T["s.del.restored"] else T["err", "e" to (r?.err() ?: T["srv.off"])])
                } }, enabled = busy != id) { Text(T["s.del.restore"]) }
            }
        }
    }
}
