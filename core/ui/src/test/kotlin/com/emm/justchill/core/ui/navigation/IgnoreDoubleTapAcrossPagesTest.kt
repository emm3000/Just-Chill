package com.emm.justchill.core.ui.navigation

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.KeyboardMode
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val WITHIN_A_DOUBLE_TAP_MILLIS: Long = 100L

private const val AFTER_A_DOUBLE_TAP_MILLIS: Long = 400L

private const val EDITOR: String = "editor"

private enum class ProbePage { List, Editor }

@RunWith(RobolectricTestRunner::class)
class IgnoreDoubleTapAcrossPagesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var page: ProbePage by mutableStateOf(ProbePage.List)
    private val handled: MutableList<String> = mutableListOf()
    private val scroll: ScrollState = ScrollState(initial = 0)
    private val finger: Offset = Offset(x = 100f, y = 200f)

    @Test
    fun `a double tap presses nothing on the page that it opened`() {
        openTheEditor()

        touchAfter(WITHIN_A_DOUBLE_TAP_MILLIS) { click(finger) }

        assertEquals(emptyList(), handled)
    }

    @Test
    fun `a finger that lands a little to the side is still a double tap`() {
        openTheEditor()

        touchAfter(WITHIN_A_DOUBLE_TAP_MILLIS) { click(finger + Offset(x = 20.dp.toPx(), y = 0f)) }

        assertEquals(emptyList(), handled)
    }

    @Test
    fun `a tap that comes later is a tap of its own`() {
        openTheEditor()

        touchAfter(AFTER_A_DOUBLE_TAP_MILLIS) { click(finger) }

        assertEquals(listOf("tap"), handled)
    }

    @Test
    fun `a tap at once in another place is a tap of its own`() {
        openTheEditor()

        touchAfter(WITHIN_A_DOUBLE_TAP_MILLIS) { click(finger + Offset(x = 0f, y = 28.dp.toPx())) }

        assertEquals(listOf("tap"), handled)
    }

    @Test
    fun `two taps in a row on one page are two taps`() {
        openTheEditor()

        touchAfter(AFTER_A_DOUBLE_TAP_MILLIS) { click(finger) }
        touchAfter(WITHIN_A_DOUBLE_TAP_MILLIS) { click(finger) }

        assertEquals(listOf("tap", "tap"), handled)
    }

    @Test
    fun `two taps in a row are two taps when a page inside this one has a guard of its own`() {
        composeRule.setContent {
            Box(modifier = Modifier.ignoreDoubleTapAcrossPages { "outer page" }) {
                Box(modifier = Modifier.ignoreDoubleTapAcrossPages { "inner page" }) {
                    Box(Modifier.fillMaxSize().clickable { handled += "tap" })
                }
            }
        }

        repeat(2) { touchAfter(WITHIN_A_DOUBLE_TAP_MILLIS) { click(finger) } }

        assertEquals(listOf("tap", "tap"), handled)
    }

    @Test
    fun `a finger beside the one that repeats its tap is heard`() {
        openTheEditor()

        touchAfter(WITHIN_A_DOUBLE_TAP_MILLIS) {
            down(pointerId = 0, position = finger)
            down(pointerId = 1, position = finger + Offset(x = 0f, y = 250f))
            up(pointerId = 1)
            up(pointerId = 0)
        }

        assertEquals(listOf("other"), handled)
    }

    @Test
    fun `a quick swipe that starts at once flings the page past the finger`() {
        openTheEditor()
        val travel: Float = 180f

        touchAfter(WITHIN_A_DOUBLE_TAP_MILLIS) {
            swipe(start = finger, end = finger - Offset(x = 0f, y = travel), durationMillis = 80L)
        }

        assertTrue(scroll.value > 2 * travel, "scrolled ${scroll.value} px for a finger that moved $travel px")
    }

    @Test
    fun `a long press that starts at once is a long press`() {
        openTheEditor()

        touchAfter(WITHIN_A_DOUBLE_TAP_MILLIS) { longClick(finger) }

        assertEquals(listOf("long press"), handled)
    }

    @Test
    fun `what TalkBack activates at once is pressed`() {
        openTheEditor()

        composeRule.onNodeWithTag(EDITOR).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf("tap"), handled)
    }

    @Test
    fun `a key pressed at once is heard`() {
        openTheEditor()

        composeRule.onNodeWithTag(EDITOR).performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.onNodeWithTag(EDITOR).performKeyInput { pressKey(Key.Enter) }

        assertEquals(listOf("tap"), handled)
    }

    private fun openTheEditor() {
        composeRule.setContent {
            CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                Box(modifier = Modifier.fillMaxSize().ignoreDoubleTapAcrossPages { page }) {
                    when (page) {
                        ProbePage.List -> Box(Modifier.fillMaxSize().clickable { page = ProbePage.Editor })
                        ProbePage.Editor -> EditorProbe()
                    }
                }
            }
        }
        composeRule.onRoot().performTouchInput { click(finger) }
        composeRule.waitForIdle()
        assertEquals(ProbePage.Editor, page)
    }

    private fun touchAfter(gapMillis: Long, touch: TouchInjectionScope.() -> Unit) {
        composeRule.onRoot().performTouchInput {
            advanceEventTime(gapMillis)
            touch()
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun EditorProbe() {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(
                Modifier
                    .testTag(EDITOR)
                    .fillMaxWidth()
                    .height(300.dp)
                    .combinedClickable(onLongClick = { handled += "long press" }, onClick = { handled += "tap" }),
            )
            Box(Modifier.fillMaxWidth().height(2_000.dp).clickable { handled += "other" })
        }
    }
}
