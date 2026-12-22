package org.vestacorelabs.kohai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar

/*
 * * The same as the site's (personActivity in app_block.js): numbers, the grid of
 * days over half a year, what they did most, what they wrote, their practice, and lately.
 */
@Composable
fun PersonActivity(st: AppState, uid: String) {
    val k = LocalLook.current
    val u = Repo.user(uid) ?: return
    var j by remember(uid) { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(uid) { j = withContext(Dispatchers.IO) { try { Net.get("/api/person/$uid/activity").json } catch (e: Exception) { null } } ?: JSONObject() }
    val name = u.optString("display")
    val posts = Repo.list("extra").filter { (it.optString("byId") == uid || it.optString("by") == name) && !it.optBoolean("del") }
    var comments = 0
    Repo.D.optJSONObject("comments")?.let { all -> all.keys().forEach { key -> all.optJSONArray(key)?.let { a -> for (i in 0 until a.length()) if (a.optJSONArray(i)?.optString(0) == name) comments++ } } }
    val res = Repo.D.optJSONObject("drillres")?.optJSONObject(uid) ?: JSONObject()
    val tried = res.length(); val passedN = res.keys().asSequence().count { res.optJSONObject(it)?.let { r -> r.optBoolean("pass") || r.optInt("pass") == 1 } == true }
    val days = j?.optJSONObject("days") ?: JSONObject()
    val kinds = j?.optJSONObject("kinds") ?: JSONObject()
    val pubAct = j?.optBoolean("pub") == true || Repo.isPublic

    @Composable
    fun Tile(icon: ImageVector, n: String, label: String, modifier: Modifier) {
        Column(modifier.clip(RoundedCornerShape(k.rs)).background(k.surface2).padding(12.dp)) {
            Icon(icon, null, tint = k.primary, modifier = Modifier.size(18.dp))
            Text(n, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = k.text)
            Text(label, style = MaterialTheme.typography.bodySmall, color = k.muted)
        }
    }
    Panel {
        // a public network: what the person put on it, not reads, active days or practice (app/person.py)
        val tiles = if (pubAct) listOf(Triple(Icons.Outlined.EditNote, "${posts.size}", T["s.act.posts"]), Triple(Icons.Outlined.Chat, "$comments", T["s.act.comments"]))
        else listOf(Triple(Icons.Outlined.EditNote, "${posts.size}", T["s.act.posts"]), Triple(Icons.Outlined.Chat, "$comments", T["s.act.comments"]),
            Triple(Icons.Outlined.Visibility, "${kinds.optInt("ev.read")}", T["s.act.reads"]), Triple(Icons.Outlined.Quiz, if (tried > 0) "$passedN/$tried" else "0", T["s.act.drills"]),
            Triple(Icons.Outlined.CalendarMonth, "${days.length()}", T["s.act.days"]))
        tiles.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (ic, n, l) -> Tile(ic, n, l, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    // the grid of days: a column a week, the newest at the end (scrolled to it)
    if (!pubAct) Panel {
        PanelTitle(T["s.act.grid"], Icons.Outlined.CalendarMonth)
        Text(T["s.act.gridH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val today = cal.timeInMillis
        val start = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -7 * 26 + 1 - ((get(Calendar.DAY_OF_WEEK)) % 7)) }
        val vals = days.keys().asSequence().map { days.optInt(it) }.toList(); val mx = (vals.maxOrNull() ?: 1).coerceAtLeast(1)
        val scroll = rememberScrollState()
        LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
        Box(Modifier.fillMaxWidth().horizontalScroll(scroll).padding(top = 8.dp)) {
            val cell = 12.dp; val gap = 3.dp
            Canvas(Modifier.width((cell + gap) * 27).height((cell + gap) * 7)) {
                val c = cell.toPx(); val g = gap.toPx()
                val day = start.clone() as Calendar
                for (w in 0 until 27) for (d in 0 until 7) {
                    val x = (day.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, w * 7 + d) }
                    if (x.timeInMillis > today) continue
                    val key = "%04d-%02d-%02d".format(x.get(Calendar.YEAR), x.get(Calendar.MONTH) + 1, x.get(Calendar.DAY_OF_MONTH))
                    val n = days.optInt(key)
                    val a = when { n == 0 -> 0f; n <= mx * .25 -> .3f; n <= mx * .5 -> .55f; n <= mx * .75 -> .78f; else -> 1f }
                    drawRoundRect(if (n == 0) k.line else k.primary.copy(alpha = a), Offset(w * (c + g), d * (c + g)), Size(c, c), CornerRadius(3.dp.toPx()))
                }
            }
        }
    }
    // what they did most
    val top = kinds.keys().asSequence().map { it to kinds.optInt(it) }.sortedByDescending { it.second }.take(6).toList()
    if (top.isNotEmpty()) Panel {
        PanelTitle(T["s.act.kinds"])
        val mx = top.first().second.coerceAtLeast(1)
        top.forEach { (key, n) ->
            val label = T["s.act.k.$key"].takeIf { !it.startsWith("s.") } ?: T["s.act.k.other"]
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = k.text, modifier = Modifier.width(120.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(99.dp)).background(k.line)) {
                    Box(Modifier.fillMaxWidth(n.toFloat() / mx).height(10.dp).clip(RoundedCornerShape(99.dp)).background(k.primary)) }
                Text("$n", style = MaterialTheme.typography.bodyMedium, color = k.text, modifier = Modifier.padding(start = 8.dp).width(36.dp))
            }
        }
    } else if (j != null) Panel { Text(T["s.act.none"], Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.muted) }
    // what they wrote
    Panel {
        PanelTitle(T["s.act.mine"], Icons.Outlined.EditNote)
        if (posts.isEmpty()) Text(T["s.common.none"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        posts.take(8).forEach { p ->
            Row(Modifier.fillMaxWidth().clickable { st.go(Screen.Post(p.optString("id"))) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(typeIcon(p.optString("type")), null, tint = k.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(p.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    // practice
    if (!pubAct) Panel {
        PanelTitle(T["s.act.practice"], Icons.Outlined.School)
        val rows = res.keys().asSequence().mapNotNull { did -> Repo.list("drills").firstOrNull { it.optString("id") == did }?.let { it to (res.optJSONObject(did) ?: JSONObject()) } }
            .sortedByDescending { it.second.optLong("at") }.take(8).toList()
        if (rows.isEmpty()) Text(T["s.act.notYet"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        rows.forEach { (d, r) ->
            val ok = r.optBoolean("pass") || r.optInt("pass") == 1
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.Replay, null, tint = if (ok) k.ok else k.muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(d.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
                // a pass on written answers the person compared with the sample himself shows apart (as on the site)
                Text(if (ok) T[if (r.optInt("self") == 1) "s.act.self" else "s.act.passed"] else T["s.act.best", "x" to r.optString("best", r.optString("last"))], style = MaterialTheme.typography.bodySmall, color = k.muted)
            }
        }
    }
    // lately
    val latest = j?.optJSONArray("latest")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
    if (latest.isNotEmpty()) Panel {
        PanelTitle(T["s.act.latest"])
        latest.take(15).forEach { e ->
            val v = e.optJSONObject("vars") ?: JSONObject()
            val pairs = v.keys().asSequence().map { it to (v.opt(it)?.toString() ?: "") }.toList().toTypedArray()
            val text = T.get("s." + e.optString("key"), *pairs).takeIf { !it.startsWith("s.") } ?: e.optString("key")
            val ts = Calendar.getInstance().apply { timeInMillis = e.optLong("ts") }
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(text, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
                Text("%d.%d %02d:%02d".format(ts.get(Calendar.DAY_OF_MONTH), ts.get(Calendar.MONTH) + 1, ts.get(Calendar.HOUR_OF_DAY), ts.get(Calendar.MINUTE)),
                    style = MaterialTheme.typography.bodySmall, color = k.muted, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
