package org.vestacorelabs.kohai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp

/*
 * Tags as bubbles, as on the site (each tag is a chip with a check when it is already used in the
 * organization, or "new" when nobody used it yet (so a typo shows), and an x to remove it. Typing a comma or pressing
 * Enter adds the tag; under the field, the tags already in use that match what is typed. At most 8, like the site.
 * The value stays a comma list, as the rest of the screen and the server expect it.
 */
private fun tnorm(s: String) = s.lowercase().replace(Regex("[֑-ׇ]"), "").trim()

/** The tags already used in the organization's posts, with how many posts use each. */
private fun knownTags(): Map<String, Int> {
    val m = LinkedHashMap<String, Int>()
    Repo.posts().forEach { p -> p.optJSONArray("tags")?.let { a -> for (i in 0 until a.length()) a.optString(i).trim().takeIf { it.isNotEmpty() }?.let { m[it] = (m[it] ?: 0) + 1 } } }
    return m
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val k = LocalLook.current
    val list = value.split(",", "،").map { it.trim().trimStart('#') }.filter { it.isNotEmpty() }
    val known = remember(Repo.D) { knownTags() }
    var typed by remember { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    // a tap anywhere in the box puts the cursor in the field
    // 
    val fr = remember { androidx.compose.ui.focus.FocusRequester() }
    fun add(raw: String) {
        var x = raw.trim().trimStart('#').replace(",", " ").trim()
        if (x.isEmpty()) return
        known.keys.firstOrNull { tnorm(it) == tnorm(x) }?.let { x = it }
        if (list.none { tnorm(it) == tnorm(x) } && list.size < 8) onChange((list + x).joinToString(", "))
        typed = ""
    }
    fun remove(i: Int) = onChange(list.filterIndexed { j, _ -> j != i }.joinToString(", "))
    Column(modifier) {
        Text(T["tg.label"], style = MaterialTheme.typography.labelMedium, color = if (focused) k.primary else k.muted, modifier = Modifier.padding(bottom = 4.dp))
        FlowRow(Modifier.fillMaxWidth().clip(RoundedCornerShape(k.rs)).border(if (focused) 2.dp else 1.dp, if (focused) k.primary else k.line, RoundedCornerShape(k.rs))
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { runCatching { fr.requestFocus() } }
            .padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            list.forEachIndexed { i, x ->
                val isKnown = known.keys.any { tnorm(it) == tnorm(x) }
                Row(Modifier.clip(RoundedCornerShape(999.dp)).background(if (isKnown) k.tonal else k.surface2)
                    .border(1.dp, if (isKnown) k.tonal else k.line, RoundedCornerShape(999.dp)).padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (isKnown) Icons.Outlined.Check else Icons.Outlined.Add, null, tint = if (isKnown) k.onTonal else k.muted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("#$x", style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Content), color = if (isKnown) k.onTonal else k.text)
                    if (!isKnown) Text(" " + T["tg.new"], style = MaterialTheme.typography.labelSmall, color = k.warn)
                    Icon(Icons.Outlined.Close, T["tg.rm"], tint = if (isKnown) k.onTonal else k.muted,
                        modifier = Modifier.padding(start = 4.dp).size(22.dp).clip(RoundedCornerShape(999.dp)).clickable { remove(i) }.padding(3.dp))
                }
            }
            if (list.size < 8) BasicTextField(typed, { v -> if (v.contains(",") || v.contains("،") || v.contains("\n")) { v.split(",", "،", "\n").dropLast(1).forEach { add(it) }; typed = v.split(",", "،", "\n").last() } else typed = v.take(40) },
                singleLine = true, cursorBrush = SolidColor(k.primary),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = k.text, textDirection = TextDirection.Content),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add(typed) }),
                modifier = (if (list.isEmpty()) Modifier.fillMaxWidth() else Modifier.widthIn(min = 120.dp)).focusRequester(fr).padding(vertical = 6.dp, horizontal = 4.dp).onFocusChanged { focused = it.isFocused },
                decorationBox = { inner -> if (typed.isEmpty() && list.isEmpty()) Text(T["tg.ph"], style = MaterialTheme.typography.bodyLarge, color = k.muted); inner() })
        }
        // the tags in use that match, most used first; and "new tag" when what is typed is not one of them
        val q = tnorm(typed.trimStart('#'))
        val used = list.map { tnorm(it) }
        val sug = known.entries.filter { (t, _) -> tnorm(t) !in used && (q.isEmpty() || tnorm(t).contains(q)) }.sortedByDescending { it.value }.take(6)
        if (focused && (sug.isNotEmpty() || q.isNotEmpty()) && list.size < 8) FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            sug.forEach { (t, n) ->
                Row(Modifier.clip(RoundedCornerShape(999.dp)).border(1.dp, k.line, RoundedCornerShape(999.dp)).clickable { add(t) }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("#$t", style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Content), color = k.text)
                    Text("  " + T["tg.uses", "n" to n], style = MaterialTheme.typography.labelSmall, color = k.muted)
                }
            }
            if (q.isNotEmpty() && known.keys.none { tnorm(it) == q })
                Row(Modifier.clip(RoundedCornerShape(999.dp)).background(k.surface2).clickable { add(typed) }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Add, null, tint = k.primary, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                    Text(T["tg.create", "x" to typed.trim().trimStart('#')], style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Content), color = k.primary)
                }
        }
        Text(T["tg.help"], style = MaterialTheme.typography.bodySmall, color = k.muted, modifier = Modifier.padding(top = 6.dp))
    }
}
