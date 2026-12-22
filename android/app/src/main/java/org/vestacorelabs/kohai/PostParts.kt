package org.vestacorelabs.kohai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

/* What the site shows on a post and its card that the app did not: votes, tags and the unit on the card, who can
   read a post, who wrote it, the equipment sticker, a report that a guide is out of date, "For you" on the home page
   and the order of the list. Every rule here is the site's own (client/template.html: canSeePost, audience, votesN,
   visLabel, sortPosts; practice_block.js: r10ForYou; qa_block.js: reportModal), so both show the same thing. */

/** An organization setting, with the site's default when it was never set (ORGDEF in the page). */
fun orgOn(key: String, default: Int = 1): Boolean = (Repo.D.optJSONObject("org")?.opt(key) ?: default).let { it != 0 && it != false && it != "0" }

fun myVote(id: String): Int = Repo.D.optJSONObject("votes")?.optInt(id) ?: 0
fun votesN(p: JSONObject): Int = p.optInt("votes") + myVote(p.optString("id"))
fun savedN(p: JSONObject): Int = p.optInt("saved") + (if (Repo.D.optJSONObject("solved")?.optInt(p.optString("id")) == 1) 1 else 0)

/** Is the unit [u] the unit [a], or somewhere under it. */
fun isUnder(u: String?, a: String?): Boolean {
    if (u.isNullOrEmpty() || a.isNullOrEmpty()) return false
    val parent = Repo.units().associate { it.optString("id") to it.optString("parent") }
    val seen = HashSet<String>(); var x: String? = u
    while (!x.isNullOrEmpty() && x != "null" && seen.add(x)) { if (x == a) return true; x = parent[x] }
    return false
}

fun unitsOf(u: JSONObject): List<String> = u.optJSONArray("units")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()

fun canSeePost(u: JSONObject, p: JSONObject): Boolean {
    val units = unitsOf(u)
    if (p.optBoolean("public")) return units.isEmpty()
    if (units.isEmpty()) return false
    if (p.optString("by") == u.optString("display")) return true
    if (p.optString("vis", "org").ifEmpty { "org" } == "org") return true
    val editsAll = Repo.list("assign").any { a -> a.optString("user") == u.optString("id") && a.optString("scope") == "org" &&
        Repo.list("roles").firstOrNull { it.optString("id") == a.optString("role") }?.optJSONArray("perms")?.let { ps -> (0 until ps.length()).any { ps.optString(it) == "edit_all" } } == true }
    // a post limited to chosen units (the site's): anyone in one of them or under it
    if (p.optString("vis") == "units") return editsAll || units.any { x -> p.optJSONArray("units")?.let { a -> (0 until a.length()).any { isUnder(x, a.optString(it)) } } == true }
    return editsAll || units.any { isUnder(it, p.optString("unit")) }
}

fun audience(p: JSONObject): List<JSONObject> = Repo.list("users").filter { !it.optBoolean("blocked") && it.optInt("blocked") != 1 && canSeePost(it, p) }

/** Who a post is for, in the site's words: the whole organization, or the name of its unit. */
fun visLabel(p: JSONObject): Pair<Boolean, String> =
    if (p.optString("vis", "org").ifEmpty { "org" } == "org") true to T["s.vis.org"]
    else if (p.optString("vis") == "units") false to (p.optJSONArray("units")?.let { a -> (0 until a.length()).map { Repo.unitName(a.optString(it), T.lang) } } ?: emptyList()).filter { it.isNotEmpty() }
        .let { ns -> if (ns.size > 2) T["s.r10.v.units", "a" to ns.take(2).joinToString(", "), "n" to ns.size - 2] else ns.joinToString(", ").ifEmpty { "?" } }
    else false to Repo.unitName(p.optString("unit"), T.lang).ifEmpty { "?" }

/** The order of the home list, as on the site: newest, most votes, saved the most calls. */
fun sortPosts(list: List<JSONObject>, by: String): List<JSONObject> = when (by) {
    "votes" -> list.sortedByDescending { votesN(it) }
    "saved" -> list.sortedByDescending { savedN(it) }
    else -> list
}

/** Up and down with the number between them. One press votes, the same press again takes the vote back. */
@Composable
fun VoteBox(st: AppState, p: JSONObject) = VoteRow(st, "votes", p.optString("id"), p.optInt("votes"))

/** The same for an answer (kept apart from the posts' votes, as on the site: D.avotes). */
@Composable
fun AnsVoteBox(st: AppState, a: JSONObject) = VoteRow(st, "avotes", a.optString("id"), a.optInt("votes"))

fun ansVotes(a: JSONObject): Int = a.optInt("votes") + (Repo.D.optJSONObject("avotes")?.optInt(a.optString("id")) ?: 0)

@Composable
private fun VoteRow(st: AppState, key: String, id: String, others: Int) {
    if (!orgOn("votes") || Repo.isPublic || id.isEmpty()) return
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val mine = Repo.D.optJSONObject(key)?.optInt(id) ?: 0
    fun vote(d: Int) { scope.launch {
        val r = st.io { Repo.edit(listOf(key)) { x -> (x.optJSONObject(key) ?: JSONObject().also { x.put(key, it) }).put(id, if (mine == d) 0 else d) } }.getOrNull()
        st.changed()
        if (r?.ok != true) st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
    } }
    val shape = RoundedCornerShape(999.dp)
    Row(Modifier.clip(shape).border(1.dp, k.line, shape).background(k.surface), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.clip(shape).background(if (mine == 1) k.tonal else k.surface).clickable { vote(1) }.padding(horizontal = 10.dp, vertical = 8.dp)
            .semantics { contentDescription = T["s.lk.up"] }) { Icon(Icons.Outlined.ArrowUpward, null, tint = if (mine == 1) k.primary else k.muted, modifier = Modifier.size(18.dp)) }
        Text("${others + mine}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = k.numFont, fontWeight = FontWeight.SemiBold), color = k.text,
            modifier = Modifier.padding(horizontal = 4.dp))
        Box(Modifier.clip(shape).background(if (mine == -1) k.warnBg else k.surface).clickable { vote(-1) }.padding(horizontal = 10.dp, vertical = 8.dp)
            .semantics { contentDescription = T["s.lk.down"] }) { Icon(Icons.Outlined.ArrowDownward, null, tint = if (mine == -1) k.warn else k.muted, modifier = Modifier.size(18.dp)) }
    }
}

/** The tags of a post as small chips. With [open], each one opens the home list filtered by it. */
@Composable
fun TagChips(p: JSONObject, small: Boolean = true, open: ((String) -> Unit)? = null) {
    val tg = p.optJSONArray("tags")?.takeIf { it.length() > 0 } ?: return
    val k = LocalLook.current
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until tg.length()) { val tag = tg.optString(i)
            Text("#$tag", style = (if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(textDirection = Auto), color = k.onTonal,
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(k.tonal).then(if (open != null) Modifier.clickable { open(tag) } else Modifier)
                    .padding(horizontal = if (small) 9.dp else 12.dp, vertical = if (small) 4.dp else 8.dp)) }
    }
}

/** On a card: the unit a post is limited to. A post for the whole organization says nothing, as most are. */
@Composable
fun UnitPill(p: JSONObject) {
    if (Repo.isPublic) return
    val (org, label) = visLabel(p); if (org) return
    val k = LocalLook.current
    Row(Modifier.clip(RoundedCornerShape(999.dp)).background(k.surface2).padding(horizontal = 8.dp, vertical = 3.dp).semantics(mergeDescendants = true) { contentDescription = T["s.aud.visTo"] + " " + label },
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Groups, null, tint = k.muted, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(textDirection = Auto), color = k.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** "Saved N calls", in the site's words. */
@Composable
fun SavedPill(n: Int) {
    val k = LocalLook.current
    Text(T["s.p.saved", "n" to n], style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = k.ok,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(k.okBg).padding(horizontal = 9.dp, vertical = 3.dp))
}

/** A question on a card: how many answers, and whether one of them worked. */
@Composable
fun AnswersLine(id: String) {
    val k = LocalLook.current
    val n = Repo.answers(id).size
    val worked = !Repo.D.optJSONObject("accept")?.optString(id).isNullOrEmpty()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(if (n > 0) T["s.p.answers", "n" to n] else T["s.p.waiting"], style = MaterialTheme.typography.labelMedium, color = if (n > 0) k.text else k.muted)
        if (worked) Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, null, tint = k.ok, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp))
            Text(T["s.p.solved"], style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = k.ok) }
    }
}

/** "For you": new posts from my own units and practice I have not passed, three of each at most (r10ForYou). */
@Composable
fun ForYouCard(st: AppState) {
    if (Repo.isPublic) return
    val me = Repo.meUser() ?: return
    val mine = unitsOf(me); if (mine.isEmpty()) return
    val ps = Repo.posts().filter { p -> !p.optBoolean("public") && p.optString("by") != me.optString("display") && canSeePost(me, p) && mine.any { isUnder(p.optString("unit"), it) } }.take(3)
    val res = Repo.D.optJSONObject("drillres")?.optJSONObject(Repo.me)
    val ds = Repo.list("drills").filter { d -> res?.optJSONObject(d.optString("id"))?.let { it.optBoolean("pass") || it.optInt("pass") == 1 } != true }.take(3)
    if (ps.isEmpty() && ds.isEmpty()) return
    val k = LocalLook.current
    Panel(pad = androidx.compose.foundation.layout.PaddingValues(14.dp, 12.dp, 14.dp, 6.dp)) {
        Text(T["s.r10.fy"], style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = k.text)
        Spacer(Modifier.height(4.dp))
        @Composable fun row(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, go: () -> Unit) =
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).clickable { go() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = k.primary, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto, fontWeight = FontWeight.SemiBold), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = k.muted)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = k.muted)
            }
        ps.forEach { p -> row(typeIcon(p.optString("type")), p.optString("title"), Repo.unitName(p.optString("unit"), T.lang).let { if (it.isEmpty()) "" else T["s.r10.fyPost", "x" to it] }) { st.go(Screen.Post(p.optString("id"))) } }
        ds.forEach { d -> row(Icons.Outlined.Quiz, d.optString("title"), T["s.r10.fyDrill"]) { st.go(Screen.Page("drill", d.optString("id"))) } }
    }
}

/** The order of the list, next to the kinds of post: one button that opens the three choices. */
@Composable
fun SortButton(by: String, pick: (String) -> Unit) {
    val k = LocalLook.current
    var open by remember { mutableStateOf(false) }
    val keys = listOf("new") + (if (orgOn("votes") && !Repo.isPublic) listOf("votes") else emptyList()) + listOf("saved")
    Box {
        Row(Modifier.clip(RoundedCornerShape(k.rs)).border(1.dp, k.line, RoundedCornerShape(k.rs)).background(k.surface).clickable { open = true }.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.Sort, null, tint = k.text, modifier = Modifier.size(17.dp))
            Text(T["s.feed.sort.$by"], style = MaterialTheme.typography.labelLarge, color = k.text)
        }
        DropdownMenu(open, { open = false }, containerColor = k.surface) {
            keys.forEach { x -> DropdownMenuItem({ Text(T["s.feed.sort.$x"], color = if (x == by) k.primary else k.text, fontWeight = if (x == by) FontWeight.SemiBold else FontWeight.Normal) }, { open = false; pick(x) }) }
        }
    }
}

/** Who can read this post: the whole organization or one unit, how many people, and their names on request. */
@Composable
fun AudiencePanel(p: JSONObject) {
    if (Repo.isPublic || p.optBoolean("public")) return
    val k = LocalLook.current
    val who = audience(p); val (org, label) = visLabel(p)
    var names by remember { mutableStateOf(false) }
    Panel {
        PanelTitle(T["s.aud.visTo"].trimEnd(':', ' '), Icons.Outlined.Visibility)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (org) Icons.Outlined.Business else Icons.Outlined.Groups, null, tint = k.muted, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto, fontWeight = FontWeight.SemiBold), color = k.text, modifier = Modifier.weight(1f), textAlign = Side)
            Text(T["s.aud.count", "n" to who.size], style = MaterialTheme.typography.bodySmall, color = k.muted)
        }
        if (who.isNotEmpty()) TextButton({ names = !names }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text(T["s.aud.names"]) }
        if (names) who.forEach { u ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(u.optString("display"), 22.dp); Spacer(Modifier.width(8.dp))
                Text(u.optString("display"), style = MaterialTheme.typography.bodyMedium.copy(textDirection = Auto), color = k.text)
            }
        }
    }
}

/** Who wrote it, with how many posts they have. */
@Composable
fun AuthorPanel(p: JSONObject) {
    if (Repo.isPublic) return
    val by = p.optString("by"); if (by.isEmpty()) return
    val k = LocalLook.current
    val n = Repo.posts().count { it.optString("by") == by }
    Panel {
        PanelTitle(T["s.p.author"], Icons.Outlined.Person)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(by, 36.dp); Spacer(Modifier.width(10.dp))
            Column {
                Text(T.who(by), style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto, fontWeight = FontWeight.SemiBold), color = k.text)
                Text(if (n == 1) T["s.cat.posts1"] else T["s.p.moreBy", "n" to n], style = MaterialTheme.typography.bodySmall, color = k.muted)
            }
        }
    }
}

/** The sticker for the equipment: make one in the stickers page with this post chosen, or copy the post's link. */
@Composable
fun StickerPanel(st: AppState, p: JSONObject) {
    if (Repo.isPublic || p.optBoolean("public")) return
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val link = Net.base + "/?page=post&id=" + p.optString("id")
    Panel {
        PanelTitle(T["s.qr.title"], Icons.Outlined.QrCode2)
        Text(T["s.p.qr"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KButton({ Repo.stickerSeed = p.optString("id"); st.go(Screen.Page("qr")) }) { Icon(Icons.Outlined.QrCode2, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.qrw.make"]) }
            KOutlined({
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(ClipData.newPlainText(p.optString("title"), link))
                scope.launch { st.snack.showSnackbar(T["s.p.copied"]) }
            }) { Icon(Icons.Outlined.Link, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.qr.copy"]) }
        }
    }
}

/** "Something here is out of date?": a reader tells the editors which step changed. Kept as the site keeps it (D.reviews). */
@Composable
fun ReportPanel(st: AppState, p: JSONObject) {
    val me = Repo.meUser() ?: return
    if (Repo.isPublic || p.optBoolean("public") || p.optString("type") != "guide" || unitsOf(me).isEmpty()) return
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    Panel {
        PanelTitle(T["s.qa.repT"], Icons.Outlined.Flag)
        Text(T["s.qa.repH"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        Spacer(Modifier.height(8.dp))
        KOutlined({ open = true }) { Icon(Icons.Outlined.Flag, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(T["s.qa.repBtn"]) }
    }
    if (!open) return
    val steps = p.optJSONArray("steps") ?: JSONArray()
    var step by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    var need by remember { mutableStateOf(false) }
    var pickStep by remember { mutableStateOf(false) }
    fun stepName(i: Int) = if (i == 0) T["s.qa.repAll"] else "$i. " + (steps.optJSONArray(i - 1)?.optString(1) ?: "").take(60)
    AlertDialog(onDismissRequest = { open = false }, containerColor = k.surface,
        title = { Text(T["s.qa.repTitle"], color = k.text) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(p.optString("title"), style = MaterialTheme.typography.bodySmall.copy(textDirection = Auto), color = k.muted)
            if (steps.length() > 0) Box {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).border(1.dp, k.line, RoundedCornerShape(k.rs)).clickable { pickStep = true }.padding(12.dp)) {
                    Text(T["s.qa.repStep"], style = MaterialTheme.typography.labelMedium, color = k.muted)
                    Text(stepName(step), style = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(pickStep, { pickStep = false }, containerColor = k.surface) {
                    for (i in 0..steps.length()) DropdownMenuItem({ Text(stepName(i), color = k.text, maxLines = 2, overflow = TextOverflow.Ellipsis) }, { step = i; pickStep = false })
                }
            }
            OutlinedTextField(note, { note = it.take(600); need = false }, colors = fieldColors(), label = { Text(T["s.qa.repNote"]) }, placeholder = { Text(T["s.qa.repPh"]) },
                isError = need, supportingText = if (need) ({ Text(T["s.qa.repNeed"]) }) else null, minLines = 3, modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = Auto))
        } },
        confirmButton = { TextButton({
            val text = note.trim()
            if (text.isEmpty()) { need = true; return@TextButton }
            open = false
            scope.launch {
                val r = st.io { Repo.edit(listOf("reviews")) { x ->
                    val old = x.optJSONArray("reviews") ?: JSONArray()
                    val a = JSONArray().put(JSONObject().put("id", Repo.newId("rv")).put("kind", "report").put("post", p.optString("id")).put("step", step).put("note", text)
                        .put("from", me.optString("display")).put("at", Repo.today()).put("st", "open"))
                    for (i in 0 until old.length()) a.put(old.get(i)); x.put("reviews", a) } }.getOrNull()
                st.changed(); note = ""; step = 0
                st.snack.showSnackbar(if (r?.ok == true) T["s.qa.repSent"] else T["err", "e" to (r?.err() ?: T["srv.off"])])
            }
        }) { Text(T["send"]) } },
        dismissButton = { TextButton({ open = false }) { Text(T["cancel"], color = k.muted) } })
}

/** "Last edited: who, when", under the head of a post that someone edited. */
fun editedLine(p: JSONObject): String? {
    val who = p.optString("editedBy"); if (who.isEmpty()) return null
    val at = p.optLong("editedAt"); if (at <= 0) return null
    val d = java.text.SimpleDateFormat("d.M.yyyy", java.util.Locale.US).format(java.util.Date(at))
    return T["s.ed.line", "n" to Repo.shownName(who), "d" to d]
}

/** The fields of work a person can choose in an organization's profile: the site's own list (FIELDS in the page). */
val ORG_FIELDS: List<JSONObject> = listOf("it" to ("מחשוב ורשתות" to "IT and networks"), "elec" to ("חשמל" to "Electrical"), "hvac" to ("מיזוג אוויר" to "HVAC"),
    "cctv" to ("מצלמות ואבטחה" to "Cameras and security"), "solar" to ("סולארי" to "Solar"), "plumb" to ("אינסטלציה" to "Plumbing"))
    .map { (id, n) -> JSONObject().put("id", id).put("name", JSONObject().put("he", n.first).put("en", n.second)) }

/** My picture in the profile, with the camera on it: choose one from the phone, change it or take it off, as on the site. */
@Composable
fun ProfilePhoto(st: AppState, u: JSONObject, size: androidx.compose.ui.unit.Dp = 64.dp) {
    val k = LocalLook.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    val has = !Repo.photoOf(u.optString("display")).isNullOrEmpty()
    fun save(value: String, done: String) = scope.launch {
        val r = st.io { Repo.setMine("photo", value) }.getOrNull(); st.changed()
        st.snack.showSnackbar(if (r?.ok == true) done else T["err", "e" to (r?.err() ?: T["srv.off"])])
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val data = st.io {
                val f = java.io.File(java.io.File(ctx.cacheDir, "photos").apply { mkdirs() }, "me-" + System.currentTimeMillis() + ".img")
                ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                smallJpeg(f).also { f.delete() }
            }.getOrNull()
            if (data == null) st.snack.showSnackbar(T["s.img.bad"]) else save(data, T["s.img.photoSaved"])
        }
    }
    Box {
        Avatar(u.optString("display"), size)
        Box(Modifier.align(Alignment.BottomEnd).size(26.dp).clip(CircleShape).background(k.primary).border(2.dp, k.surface, CircleShape)
            .clickable { if (has) menu = true else pick.launch("image/*") }.semantics { contentDescription = T[if (has) "s.img.photoChange" else "s.img.photoAdd"] },
            contentAlignment = Alignment.Center) { Icon(Icons.Outlined.PhotoCamera, null, tint = k.onPrimary, modifier = Modifier.size(15.dp)) }
        DropdownMenu(menu, { menu = false }, containerColor = k.surface) {
            DropdownMenuItem({ Text(T["s.img.photoChange"], color = k.text) }, { menu = false; pick.launch("image/*") })
            DropdownMenuItem({ Text(T["s.img.photoRemove"], color = k.warn) }, { menu = false; save("", T["set.saved"]) })
        }
    }
}

/** "Organization account" under the name, as on the site's profile. */
@Composable
fun OrgAccountBadge() {
    val k = LocalLook.current
    Row(Modifier.clip(RoundedCornerShape(999.dp)).background(k.tonal).padding(horizontal = 9.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Business, null, tint = k.onTonal, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp))
        Text(T["s.acc.isOrg"], style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = k.onTonal)
    }
}

/** The field of work in an organization's profile: none, or one of the site's fields. Saved as it is chosen. */
@Composable
fun MyFieldRow(st: AppState, u: JSONObject) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val cur = u.optString("field")
    Text(T["s.me.field"], style = MaterialTheme.typography.labelLarge, color = k.text, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
    fun set(v: String) = scope.launch {
        val r = st.io { Repo.setMine("field", v) }.getOrNull(); st.changed()
        if (r?.ok != true) st.snack.showSnackbar(T["err", "e" to (r?.err() ?: T["srv.off"])])
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        KChip(T["s.common.none"], cur.isEmpty()) { if (cur.isNotEmpty()) set("") }
        ORG_FIELDS.forEach { f -> val id = f.optString("id"); KChip(Repo.name(f, T.lang), cur == id) { if (cur != id) set(id) } }
    }
}
