package org.vestacorelabs.kohai

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WavingHand
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

/*
 * Getting an organization started, for the system administrator (project decisions): what is in place and what
 * is missing before everyone is invited, how the system is used, and the sample content. And for everyone, a short
 * tour on the first sign-in, with the site's own words.
 */

/** Where "Set it up" leads in the app: a native page, or the site's settings section in the in-app window. */
// "site:<the window's title>#<the site's own readiness id>": the site window jumps with the site's own rdJump, the same
// way "Set it up" works on the site
private val READY_GO = mapOf("mail" to "site:srv.mailT#mail", "backup" to "site:set.s.backup#backup", "backupPass" to "site:bk.enc#backupPass", "cert" to "site:srv.siteT#cert", "pq" to "site:srv.siteT#cert", "address" to "site:srv.siteT#address",
    "admin2" to "tab:p:people", "privacy" to "site:pv.sec#privacy", "a11y" to "page:settings/a11y", "units" to "tab:p:units", "people" to "tab:p:people", "path" to "tab:onb", "post" to "new", "app" to "site:mdm.t#app")

@Composable
fun ReadyPanels(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var ready by remember { mutableStateOf<JSONObject?>(null) }
    var usage by remember { mutableStateOf<JSONObject?>(null) }
    var tick by remember { mutableStateOf(0) }
    var all by remember { mutableStateOf(false) }
    var rdOpen by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }
    LaunchedEffect(tick) {
        st.io { Net.get("/api/admin/ready") }.getOrNull()?.takeIf { it.ok }?.json?.let { ready = it }
        st.io { Net.get("/api/admin/usage") }.getOrNull()?.takeIf { it.ok }?.json?.let { usage = it }
    }
    // the button waits while the server works, so it is not pressed again
    var busy by remember { mutableStateOf("") }
    fun sample(op: String) { if (busy.isNotEmpty()) return; busy = op; scope.launch {
        val r = st.io { Net.post("/api/admin/sample", JSONObject().put("op", op).put("lang", T.lang)) }.getOrNull()
        val e = r?.err()
        if (r?.ok == true) { st.sync(); st.snack.showSnackbar(T[if (op == "load") "s.rd.smpDone" else "s.rd.smpGone"]) }
        else if (e == "sample:none" || e == "sample:loaded") { st.sync(); st.snack.showSnackbar(T["s.$e"]) }
        else st.snack.showSnackbar(T["err", "e" to (e ?: T["srv.off"])])
        busy = ""; tick++
    } }
    ready?.let { r ->
        val items = r.optJSONArray("items")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
        val left = items.filter { !it.optBoolean("done") }; val n = items.size - left.size
        // everything in place: one short line with a button, not the whole list on top of the page
        // 
        if (left.isEmpty() && items.isNotEmpty() && !rdOpen) {
            Panel(pad = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = k.ok, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                    Text(T["s.rd.all"], style = MaterialTheme.typography.bodyMedium, color = k.ok, modifier = Modifier.weight(1f))
                    androidx.compose.material3.TextButton({ rdOpen = true }) { Text(T["rd.check"]) }
                }
            }
            return@let
        }
        Panel {
            PanelTitle(T["s.rd.t"], Icons.Outlined.RocketLaunch)
            Text(if (left.isEmpty()) T["s.rd.all"] else T["s.rd.n", "a" to n, "b" to items.size], style = MaterialTheme.typography.labelLarge, color = if (left.isEmpty()) k.ok else k.text)
            Text(T["s.rd.lead"], style = MaterialTheme.typography.bodySmall, color = k.muted)
            LinearProgressIndicator(progress = { if (items.isEmpty()) 0f else n.toFloat() / items.size }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = k.ok, trackColor = k.line)
            (left + items.filter { it.optBoolean("done") }).forEach { i ->
                val id = i.optString("id"); val done = i.optBoolean("done"); val local = id == "cert" && i.optString("x").startsWith("local")
                HorizontalDivider(color = k.line)
                Row(Modifier.fillMaxWidth().then(if (!done) Modifier.clickable {
                    val go = READY_GO[id] ?: ""
                    when { go.startsWith("site:") -> st.go(Screen.Page("site", go.substring(5))); go.startsWith("page:") -> go.substring(5).split("/").let { st.go(Screen.Page(it[0], it.getOrElse(1) { "" })) }; go.startsWith("tab:") -> st.tab(go.substring(4)); go == "new" -> st.go(Screen.New) }
                } else Modifier).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null, tint = if (done) k.ok else k.muted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(T["s.rd.$id"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (done) FontWeight.Normal else FontWeight.SemiBold), color = if (done) k.ok else k.text)
                        if (!done || local) Text(T[if (id == "mail" && i.optString("x") == "set") "s.rd.mailSet" else if (local && done) "s.rd.certLocal" else "s.rd.${id}H"],
                            style = MaterialTheme.typography.bodySmall, color = k.muted)
                    }
                    if (!done) Text(T["s.rd.go"], color = k.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
                }
            }
            HorizontalDivider(color = k.line)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.AutoStories, null, tint = k.muted, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(T["s.rd.smp"], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
                    val on = r.optBoolean("sample")
                    Text(T[if (on) "s.rd.smpOn" else "s.rd.smpH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                    KOutlined({ if (busy.isEmpty()) { if (on) ask = true else sample("load") } }) { Text(T[when { busy == "remove" -> "s.rd.smpBusyRm"; busy == "load" -> "s.rd.smpBusyLoad"; on -> "s.rd.smpRm"; else -> "s.rd.smpLoad" }]) }
                }
            }
        }
    }
    usage?.let { u ->
        val people = u.optJSONArray("people")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
        Panel {
            PanelTitle(T["s.us.t", "n" to u.optInt("days")], Icons.Outlined.Insights)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("${u.optInt("active")}/${people.size}" to "s.us.active", "${u.optInt("never")}" to "s.us.never", "${u.optInt("unread")}" to "s.us.unread", "${u.optInt("waiting")}" to "s.us.waiting").forEach { (n, l) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(k.rs)).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(n, style = MaterialTheme.typography.titleMedium.copy(fontFamily = k.numFont), color = k.primary)
                        Text(T[l], style = MaterialTheme.typography.labelSmall, color = k.muted, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
            (if (all) people else people.take(6)).forEach { p ->
                HorizontalDivider(color = k.line)
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.optString("name"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto, fontWeight = FontWeight.Medium), color = k.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (p.optLong("last") > 0) T["s.us.last"] + ": " + ago(p.optLong("last")) else T[if (p.optBoolean("temp")) "s.us.temp" else "s.us.neverIn"],
                            style = MaterialTheme.typography.bodySmall, color = if (p.optLong("last") > 0) k.muted else k.warn)
                    }
                    Text(T["s.us.ins"] + " " + p.optInt("in") + " · " + T["s.us.reads"] + " " + p.optInt("read"), style = MaterialTheme.typography.labelMedium, color = k.muted)
                }
            }
            if (!all && people.size > 6) TextButton({ all = true }) { Text(T["s.us.all"] + " (${people.size})") }
            Text(T["s.us.top"], style = MaterialTheme.typography.labelLarge, color = k.muted, modifier = Modifier.padding(top = 10.dp))
            val top = u.optJSONArray("top")
            if (top == null || top.length() == 0) Text(T["s.us.topNone"], style = MaterialTheme.typography.bodySmall, color = k.muted)
            for (i in 0 until (top?.length() ?: 0)) top!!.optJSONObject(i)?.let { p ->
                Row(Modifier.fillMaxWidth().clickable { st.go(Screen.Post(p.optString("id"))) }.padding(vertical = 6.dp)) {
                    Text(p.optString("title"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = Side)
                    Text("${p.optInt("n")}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont), color = k.primary)
                }
            }
            u.optJSONArray("stuck")?.takeIf { it.length() > 0 }?.let { s ->
                Text(T["s.us.stuck"], style = MaterialTheme.typography.labelLarge, color = k.muted, modifier = Modifier.padding(top = 10.dp))
                Text((0 until s.length()).mapNotNull { Repo.user(s.optString(it))?.optString("display") }.joinToString(", "), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
            }
            u.optJSONArray("misses")?.takeIf { it.length() > 0 }?.let { m ->
                Text(T["s.us.misses"], style = MaterialTheme.typography.labelLarge, color = k.muted, modifier = Modifier.padding(top = 10.dp))
                Text(T["s.us.missesH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
                Text((0 until m.length()).joinToString("  ·  ") { m.optString(it) }, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
            }
        }
    }
    if (ask) AlertDialog(onDismissRequest = { ask = false }, containerColor = k.solid, text = { Text(T["s.rd.smpRmQ"], color = k.text) },
        confirmButton = { TextButton({ ask = false; sample("remove") }) { Text(T["s.rd.smpRm"], color = k.warn) } },
        dismissButton = { TextButton({ ask = false }) { Text(T["cancel"]) } })
}

/** Where each thing the tour points at is on the screen (filled by Modifier.tourTarget). */
object TourTargets { val rects = androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>() }

fun Modifier.tourTarget(key: String): Modifier = this.then(Modifier.onGloballyPositioned { TourTargets.rects[key] = it.boundsInRoot() })

/**
 * The short tour on the first sign-in, once (the account remembers, as on the site). As in other apps:
 * the screen goes dark, a
 * ring goes around the real thing (the search box, the kinds of posts, the onboarding tab, the profile, the photo),
 * moves to the next one, and the card with the words sits next to it.
 */
@Composable
fun Tour(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val u = Repo.meUser() ?: return
    var closed by remember { mutableStateOf(false) }
    if (closed || u.optInt("toured") == 1 || u.optBoolean("toured")) return
    var at by remember { mutableStateOf(0) }
    val mentor = Repo.D.optJSONObject("mentor")?.optString(Repo.me)?.let { Repo.user(it)?.optString("display") }.orEmpty()
    val pub = Repo.isPublic
    data class Card(val target: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String, val body: String)
    val r = TourTargets.rects
    val cards = listOf(
        Card("brand", Icons.Outlined.WavingHand, T["tr.1t"], if (pub) T["s.tour.1p"] else T["tr.1", "org" to Repo.orgName(T.lang)]),
        // a public network searches before asking, not before calling
        Card("search", Icons.Outlined.Search, if (pub) T["s.tour.2tp"] else T["tr.2t"], if (pub) T["s.tour.2p"] else T["tr.2"])) +
        // the kinds of posts only where their filter is on the screen: with no posts it sat on the search button a second
        // time
        (if (r.containsKey("types")) listOf(Card("types", Icons.Outlined.Category, T["tr.3t"], T["tr.3"])) else emptyList()) +
        (if (pub || !r.containsKey("nav.onb")) emptyList() else listOf(Card("nav.onb", Icons.Outlined.School, T["tr.4t"], if (mentor.isNotEmpty()) T["tr.4", "m" to mentor] else T["tr.4b"]))) +
        listOf(Card("nav.me", Icons.Outlined.Visibility, T["tr.5t"], if (pub) T["s.tour.5p"] else T["tr.5"]),
            Card("avatar", Icons.Outlined.AddAPhoto, T["tr.6t"], T["tr.6"]))
    fun done() { closed = true; u.put("toured", 1); Repo.touch()
        scope.launch { st.io { Repo.edit(listOf("users")) { p -> val us = p.getJSONArray("users"); for (i in 0 until us.length()) us.optJSONObject(i)?.takeIf { it.optString("id") == Repo.me }?.put("toured", 1) } } } }
    val c = cards[at.coerceIn(0, cards.size - 1)]
    val last = at == cards.size - 1
    val dens = androidx.compose.ui.platform.LocalDensity.current
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var box by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var cardH by remember { mutableStateOf(0) }
    val pad = with(dens) { 8.dp.toPx() }
    val t = r[c.target]?.translate(-origin)?.inflate(pad)
    // the ring slides from one thing to the next
    val spec = androidx.compose.animation.core.tween<Float>(380)
    val l by androidx.compose.animation.core.animateFloatAsState(t?.left ?: box.width / 2f, spec, label = "l")
    val tp by androidx.compose.animation.core.animateFloatAsState(t?.top ?: box.height / 2f, spec, label = "t")
    val rt by androidx.compose.animation.core.animateFloatAsState(t?.right ?: box.width / 2f, spec, label = "r")
    val bt by androidx.compose.animation.core.animateFloatAsState(t?.bottom ?: box.height / 2f, spec, label = "b")
    val pulse by androidx.compose.animation.core.rememberInfiniteTransition(label = "p").animateFloat(0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1200), androidx.compose.animation.core.RepeatMode.Restart), label = "pv")
    val ring = k.primary
    Box(Modifier.fillMaxSize()
        .onGloballyPositioned { origin = it.positionInRoot(); box = it.size }
        // the screen under the tour does not take taps while it is open
        .pointerInput(Unit) { detectTapGestures { } }) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize().graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)) {
            drawRect(Color.Black.copy(alpha = 0.66f))
            if (t != null) {
                val corner = androidx.compose.ui.geometry.CornerRadius(minOf(bt - tp, 40.dp.toPx()) / 2f)
                drawRoundRect(Color.Black, topLeft = androidx.compose.ui.geometry.Offset(l, tp), size = androidx.compose.ui.geometry.Size(rt - l, bt - tp),
                    cornerRadius = corner, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                drawRoundRect(ring, topLeft = androidx.compose.ui.geometry.Offset(l, tp), size = androidx.compose.ui.geometry.Size(rt - l, bt - tp),
                    cornerRadius = corner, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                // a soft second ring that grows outward, so the eye finds the place
                val g = pulse * 10.dp.toPx()
                drawRoundRect(ring.copy(alpha = 0.5f * (1f - pulse)), topLeft = androidx.compose.ui.geometry.Offset(l - g, tp - g),
                    size = androidx.compose.ui.geometry.Size(rt - l + 2 * g, bt - tp + 2 * g),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner.x + g), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
            }
        }
        // the card: under the ring when the ring is in the top half, above it otherwise, in the middle when nothing is marked
        val gap = with(dens) { 14.dp.toPx() }
        val y = when {
            t == null -> (box.height - cardH) / 2f
            (tp + bt) / 2f < box.height / 2f -> bt + gap
            else -> tp - gap - cardH
        }.coerceIn(0f, (box.height - cardH).toFloat().coerceAtLeast(0f))
        Column(Modifier.align(Alignment.TopCenter).offset { androidx.compose.ui.unit.IntOffset(0, y.toInt()) }.padding(horizontal = 16.dp)
            .widthIn(max = 420.dp).fillMaxWidth().onSizeChanged { cardH = it.height }
            .clip(RoundedCornerShape(k.rs.coerceAtLeast(18.dp))).background(k.solid).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(50)).background(k.tonal), contentAlignment = Alignment.Center) {
                    Icon(c.icon, null, tint = k.onTonal, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(12.dp))
                Text(c.title, style = MaterialTheme.typography.titleLarge.copy(textDirection = Auto), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
            }
            Text(c.body, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text, modifier = Modifier.padding(top = 12.dp))
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    cards.indices.forEach { i -> Box(Modifier.size(width = if (i == at) 16.dp else 6.dp, height = 6.dp).clip(RoundedCornerShape(50))
                        .background(if (i == at) k.primary else k.line)) } }
                Spacer(Modifier.weight(1f))
                if (at > 0) TextButton({ at-- }) { Text(T["s.tour.back"]) } else TextButton({ done() }) { Text(T["s.tour.skip"]) }
                Spacer(Modifier.width(6.dp))
                KButton({ if (!last) at++ else done() }) { Text(T[if (!last) "s.tour.next" else "s.tour.done"]) }
            }
        }
    }
}
