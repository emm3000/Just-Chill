package com.emm.justchill.core.ui.navigation

import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val WITHIN_A_DOUBLE_TAP_MILLIS: Long = 100L
private const val AFTER_A_DOUBLE_TAP_MILLIS: Long = 316L

private const val PAGE: String = "page"
private const val CLOSE: String = "close"
private const val STAY: String = "stay"
private const val OTHER: String = "other"

@RunWith(RobolectricTestRunner::class)
class DoubleTapUnderASheetTest {

    private val animations: PhoneAnimations = PhoneAnimations()

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule(ComposeUiTestConfig(effectContext = animations))

    private var isOpen: Boolean by mutableStateOf(true)
    private val handled: MutableList<String> = mutableListOf()
    private val scroll: ScrollState = ScrollState(initial = 0)
    private val outsideTheSheet: Offset = Offset(x = 200f, y = 250f)

    @Before
    fun openTheSheet() {
        composeRule.setContent { EmmTheme { PageWithASheet() } }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
    }

    @Test
    fun `a double tap on a sheet presses nothing under it`() {
        val spot: Offset = closeTheSheet()

        tap(spot)

        assertEquals(emptyList(), handled)
    }

    @Test
    fun `a finger that lands a little to the side is still a double tap`() {
        val spot: Offset = closeTheSheet()

        tap(spot + Offset(x = 0f, y = -20f))

        assertEquals(emptyList(), handled)
    }

    @Test
    fun `a third tap is a tap of its own`() {
        val spot: Offset = closeTheSheet()

        repeat(2) {
            tap(spot)
            composeRule.mainClock.advanceTimeBy(WITHIN_A_DOUBLE_TAP_MILLIS)
        }

        assertEquals(listOf("tap"), handled)
    }

    @Test
    fun `a tap at once in another place is a tap of its own`() {
        val spot: Offset = closeTheSheet()

        tap(spot + Offset(x = 0f, y = -28f))

        assertEquals(listOf("tap"), handled)
    }

    @Test
    fun `a tap that comes later is a tap of its own`() {
        val spot: Offset = closeTheSheet(thenWaitMillis = AFTER_A_DOUBLE_TAP_MILLIS)

        tap(spot)

        assertEquals(listOf("tap"), handled)
    }

    @Test
    fun `a double tap outside a sheet presses nothing under it`() {
        tap(outsideTheSheet)
        composeRule.mainClock.advanceTimeBy(WITHIN_A_DOUBLE_TAP_MILLIS)

        tap(outsideTheSheet)
        composeRule.mainClock.autoAdvance = true

        composeRule.onNode(isDialog()).assertDoesNotExist()
        assertEquals(emptyList(), handled)
    }

    @Test
    fun `a double tap outside a sheet presses nothing with the animations of the phone turned off`() {
        animations.scaleFactor = 0f
        tap(outsideTheSheet)
        composeRule.mainClock.advanceTimeBy(WITHIN_A_DOUBLE_TAP_MILLIS)
        composeRule.onNode(isDialog()).assertDoesNotExist()

        tap(outsideTheSheet)

        assertEquals(emptyList(), handled)
    }

    @Test
    fun `two taps on one key of a sheet that stays open are two taps`() {
        val key: Offset = centreOf(STAY)

        tap(key)
        composeRule.mainClock.advanceTimeBy(WITHIN_A_DOUBLE_TAP_MILLIS)
        tap(key)

        assertEquals(listOf(STAY, STAY), handled)
    }

    @Test
    fun `two rows of a sheet tapped in a row are two taps`() {
        tap(centreOf(STAY))
        composeRule.mainClock.advanceTimeBy(WITHIN_A_DOUBLE_TAP_MILLIS)
        tap(centreOf(OTHER))

        assertEquals(listOf(STAY, OTHER), handled)
    }

    @Test
    fun `a quick swipe that starts at once flings the page past the finger`() {
        val spot: Offset = closeTheSheet()
        val travel: Float = 180f

        touchThePage { swipe(start = spot, end = spot - Offset(x = 0f, y = travel), durationMillis = 80L) }

        assertTrue(scroll.value > 2 * travel, "scrolled ${scroll.value} px for a finger that moved $travel px")
    }

    @Test
    fun `a long press that starts at once is a long press`() {
        val spot: Offset = closeTheSheet()

        touchThePage { longClick(spot) }

        assertEquals(listOf("long press"), handled)
    }

    @Test
    fun `what TalkBack activates at once is pressed`() {
        closeTheSheet()

        composeRule.onNodeWithTag(PAGE).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf("tap"), handled)
    }

    private fun closeTheSheet(thenWaitMillis: Long = WITHIN_A_DOUBLE_TAP_MILLIS): Offset {
        val spot: Offset = centreOf(CLOSE)
        tap(spot)
        composeRule.mainClock.advanceTimeBy(thenWaitMillis, ignoreFrameDuration = true)
        composeRule.onNode(isDialog()).assertDoesNotExist()
        return spot
    }

    private fun centreOf(tag: String): Offset {
        val node: SemanticsNode = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.positionOnScreen + Offset(x = node.size.width / 2f, y = node.size.height / 2f)
    }

    private fun tap(spotOnScreen: Offset) {
        val root: RootForTest? = composeRule.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root
        val window: View = checkNotNull(root as? ViewRootForTest).view.rootView
        val now: Long = composeRule.mainClock.currentTime
        composeRule.runOnUiThread {
            listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action: Int ->
                val event: MotionEvent = MotionEvent.obtain(now, now, action, spotOnScreen.x, spotOnScreen.y, 0)
                window.dispatchTouchEvent(event)
                event.recycle()
            }
        }
    }

    private fun touchThePage(touch: TouchInjectionScope.() -> Unit) {
        composeRule.onNode(isRoot()).performTouchInput(touch)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    @Composable
    private fun PageWithASheet() {
        Box(modifier = Modifier.fillMaxSize().padding(top = 120.dp).ignoreDoubleTapAcrossPages { PAGE }) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(scroll)) {
                Box(
                    Modifier
                        .testTag(PAGE)
                        .fillMaxWidth()
                        .height(3_000.dp)
                        .combinedClickable(onLongClick = { handled += "long press" }, onClick = { handled += "tap" }),
                )
            }
        }
        if (isOpen) {
            EmmSheet(onDismissRequest = { isOpen = false }) {
                Box(Modifier.testTag(CLOSE).fillMaxWidth().height(100.dp).clickable { isOpen = false })
                Box(Modifier.testTag(STAY).fillMaxWidth().height(100.dp).clickable { handled += STAY })
                Box(Modifier.testTag(OTHER).fillMaxWidth().height(100.dp).clickable { handled += OTHER })
            }
        }
    }
}

private class PhoneAnimations : MotionDurationScale {
    override var scaleFactor: Float = 1f
}
