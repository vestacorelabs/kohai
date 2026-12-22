package org.vestacorelabs.kohai

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Enter in the tags field makes a tag: from the keyboard's Done key, and from a real Enter key (a computer keyboard). */
@RunWith(RobolectricTestRunner::class)
@Config(application = ShotApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
@OptIn(ExperimentalTestApi::class)
class TagTest {
    @get:Rule val rule = createComposeRule()
    private var tags by mutableStateOf("")
    private fun field(): SemanticsNodeInteraction {
        T.lang = "en"
        rule.setContent { KohaiTheme("material", "light") { Surface(Modifier.fillMaxSize(), color = Color.White) { TagField(tags, { tags = it }) } } }
        return rule.onNode(hasSetTextAction())
    }
    @Test fun theKeyboardsDoneKeyMakesATag() {
        val f = field(); f.performClick(); f.performTextInput("router"); f.performImeAction(); rule.waitForIdle()
        assertEquals("router", tags)
    }
    @Test fun aRealEnterKeyMakesATag() {
        val f = field(); f.performClick(); f.performTextInput("switch"); f.performKeyInput { pressKey(Key.Enter) }; rule.waitForIdle()
        assertEquals("switch", tags)
    }
    @Test fun aLineBreakFromTheKeyboardMakesATag() {
        // some keyboards send Enter as text: a line break inside what was typed
        val f = field(); f.performClick(); f.performTextInput("vlan\n"); rule.waitForIdle()
        assertEquals("vlan", tags)
    }
}
