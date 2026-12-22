package org.vestacorelabs.kohai

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A field stays focused (the keyboard stays open) while the page scrolls by itself to show it. A trace
 * of the nested scroll showed why: those scrolls come as UserInput, the same source as a drag, with no finger on the
 * screen; letGoOnDrag now lets go only while a finger is down. A drag by a test finger did not reach clearFocus under
 * Robolectric on the old code either, so that half is checked on the phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
class KeyboardTest {
    @get:Rule val rule = createComposeRule()
    private val req = BringIntoViewRequester()
    private var bring: (() -> Unit)? = null

    private var tall by mutableStateOf(true)
    private fun page() {
        rule.setContent {
            val fm = LocalFocusManager.current
            val scope = rememberCoroutineScope()
            bring = { scope.launch { req.bringIntoView() } }
            KohaiTheme("material", "light") { Surface(Modifier.fillMaxSize(), color = Color.White) {
                // the window gets shorter when the keyboard opens (adjustResize), as on the phone
                Box(Modifier.fillMaxWidth().height(if (tall) 844.dp else 420.dp).letGoOnDrag(fm)) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("page")) {
                        Spacer(Modifier.height(1400.dp)); Text("stages")
                        var v by remember { mutableStateOf("") }
                        TextField(v, { v = it }, Modifier.fillMaxWidth().bringIntoViewRequester(req).testTag("field"))
                        Spacer(Modifier.height(600.dp))
                    }
                }
            } }
        }
    }
    @Test fun aFieldStaysFocusedWhileThePageBringsItIntoView() {
        page()
        rule.onNodeWithTag("field").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus)
        rule.waitForIdle(); rule.onNodeWithTag("field").assertIsFocused()
        rule.runOnUiThread { bring?.invoke() }; rule.waitForIdle()
        rule.onNodeWithTag("field").assertIsDisplayed().assertIsFocused()
    }
    @Test fun aFieldStaysFocusedWhenTheKeyboardMakesTheWindowShorter() {
        page()
        rule.onNodeWithTag("page").performScrollToNode(hasTestTag("field"))
        rule.onNodeWithTag("field").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus)
        rule.waitForIdle(); rule.onNodeWithTag("field").assertIsFocused()
        tall = false; rule.waitForIdle()
        rule.onNodeWithTag("field").assertIsFocused()
    }
}
