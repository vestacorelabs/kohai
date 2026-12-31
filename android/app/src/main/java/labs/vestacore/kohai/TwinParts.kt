package labs.vestacore.kohai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

/** The profile in an organization: the linked public account, moving to it, and linking or unlinking (the site's mePage). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicAccountPanel(st: AppState, u: JSONObject) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    val pub = u.optJSONObject("pub"); val on = Twin.offered(st)
    if (pub == null && !on) return
    Panel {
        PanelTitle(T["s.pn.pubT"], Icons.Outlined.Public)
        if (pub == null) Text(T["s.acc.noneOrg"], style = MaterialTheme.typography.bodySmall, color = k.muted)
        else {
            Text(T["s.pn.myPub", "n" to isolated(pub.optString("name"))], style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = k.text)
            Twin.publicUrl()?.let { Text(it.removePrefix("https://"), style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr), color = k.muted) }
        }
        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (pub == null) KButton({ st.linkStart = true }) { Icon(Icons.Outlined.Link, null); Spacer(Modifier.width(6.dp)); Text(T["s.acc.linkBtn"]) }
            else {
                if (on) KButton({ (st.ui ?: scope).launch { st.goPublic(link = false) } }) { Icon(Icons.Outlined.SwapHoriz, null); Spacer(Modifier.width(6.dp)); Text(T["s.pn.toPub"]) }
                KOutlined({ (st.ui ?: scope).launch { st.unlink() } }) { Icon(Icons.Outlined.LinkOff, null); Spacer(Modifier.width(6.dp)); Text(T["s.acc.unlink"]) }
            }
        }
    }
}

/** The two questions of linking: before going to the public network, and there, once signed in. */
@Composable
fun LinkQuestions(st: AppState) {
    val k = LocalLook.current
    val scope = rememberCoroutineScope()
    if (st.linkStart) AlertDialog(onDismissRequest = { st.linkStart = false }, containerColor = k.solid,
        title = { Text(T["s.pn.goT"]) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(T["s.pn.goP", "url" to "\u2066" + Twin.publicUrl().orEmpty().removePrefix("https://") + "\u2069"])
            Text(T["s.pn.goSafe"], style = MaterialTheme.typography.bodySmall)
        } },
        confirmButton = { TextButton({ st.linkStart = false; scope.launch { st.goPublic(link = true) } }) { Text(T["s.pn.goGo"]) } },
        dismissButton = { TextButton({ st.linkStart = false }) { Text(T["cancel"]) } })
    if (st.linkAsk) {
        var err by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
        AlertDialog(onDismissRequest = {}, containerColor = k.solid,
            title = { Text(T["s.pn.lkT"]) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(T["s.pn.lkP", "me" to isolated(Repo.meUser()?.optString("display").orEmpty())])
                Text(Twin.org?.optString("server").orEmpty().removePrefix("https://"), style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr))
                Text(T["s.pn.lkSafe"], style = MaterialTheme.typography.bodySmall)
                if (err.isNotEmpty()) Text(err, color = k.warn, style = MaterialTheme.typography.bodySmall)
            } },
            confirmButton = { TextButton({ busy = true; scope.launch { val e = st.finishLink(); busy = false; if (e == null) st.linkAsk = false else err = e } }, enabled = !busy) { Text(T["s.pn.lkGo"]) } },
            dismissButton = { TextButton({ st.linkAsk = false; scope.launch { st.io { Twin.endTrip() } } }, enabled = !busy) { Text(T["s.pn.lkNo"]) } })
    }
}
