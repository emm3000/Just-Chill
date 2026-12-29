package com.emm.justchill.core.ui.navigation

import android.view.InputDevice
import android.view.MotionEvent
import android.view.MotionEvent.PointerCoords
import android.view.MotionEvent.PointerProperties
import android.view.View
import androidx.activity.ComponentDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.KeyboardMode
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.flow.filterIsInstance
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FRAME_MILLIS: Long = 16L
private const val AT_ONCE_MILLIS: Long = 50L
private const val WITHIN_A_DOUBLE_TAP_MILLIS: Long = 100L
private const val UNTIL_THE_SHEET_IS_UP_MILLIS: Long = 200L
private const val AFTER_A_DOUBLE_TAP_MILLIS: Long = 316L
private const val PRESS_MILLIS: Long = 200L
private const val LONG_PRESS_MILLIS: Long = 500L

private const val SECOND_FINGER: Int = 1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
private const val SECOND_FINGER_DOWN: Int = MotionEvent.ACTION_POINTER_DOWN or SECOND_FINGER
private const val SECOND_FINGER_UP: Int = MotionEvent.ACTION_POINTER_UP or SECOND_FINGER

private const val PAGE: String = "page"
private const val OPTION: String = "option"
private const val NEXT: String = "next"
private const val LAST: String = "last"

private val SWIPE_DOWN: List<Float> = listOf(10f, 20f, 30f, 40f, 50f)

private enum class ProbeSheet { First, Next }

@RunWith(RobolectricTestRunner::class)
class DoubleTapThatOpensASheetTest {

    private val animations: SwitchedAnimations = SwitchedAnimations()

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule(ComposeUiTestConfig(effectContext = animations))

    private var sheet: ProbeSheet? by mutableStateOf(null)
    private val optionInteractions: MutableInteractionSource = MutableInteractionSource()
    private val pressesOfTheOption: MutableList<String?> = mutableListOf()
    private val handled: MutableList<String> = mutableListOf()
    private val aboveTheSheet: Offset = Offset(x = 200f, y = 250f)

    @Before
    fun openThePage() {
        composeRule.setContent {
            CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                EmmTheme { PageThatOpensASheet() }
            }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
    }

    @Test
    fun `the second tap outside the sheet that the first one opened leaves it open`() {
        openTheSheetFrom(aboveTheSheet)

        tap(aboveTheSheet)

        assertOpen(ProbeSheet.First)
    }

    @Test
    fun `the second tap on an option of the sheet that the first one opened presses nothing`() {
        val option: Offset = openTheSheetUnderTheFinger()

        tap(option)

        assertHandled()
    }

    @Test
    fun `the second tap leaves nothing pressed`() {
        val option: Offset = openTheSheetUnderTheFinger()

        touch(MotionEvent.ACTION_DOWN, listOf(option))
        letPass(PRESS_MILLIS)
        touch(MotionEvent.ACTION_UP, listOf(option))
        letPass(PRESS_MILLIS)

        assertEquals<List<String?>>(listOf("Press", "Cancel"), pressesOfTheOption)
    }

    @Test
    fun `a finger that lands a little to the side is still a double tap`() {
        openTheSheetFrom(aboveTheSheet)

        tap(aboveTheSheet + Offset(x = 0f, y = -20f))

        assertOpen(ProbeSheet.First)
    }

    @Test
    fun `a tap at once in another place outside the sheet closes it`() {
        openTheSheetFrom(aboveTheSheet)

        tap(aboveTheSheet + Offset(x = 0f, y = -28f))

        assertOpen(null)
    }

    @Test
    fun `a tap outside the sheet that comes later closes it`() {
        openTheSheetFrom(aboveTheSheet, thenWaitMillis = AFTER_A_DOUBLE_TAP_MILLIS)

        tap(aboveTheSheet)

        assertOpen(null)
    }

    @Test
    fun `a third tap is a tap of its own`() {
        openTheSheetFrom(aboveTheSheet)

        repeat(2) {
            tap(aboveTheSheet)
            letPass(WITHIN_A_DOUBLE_TAP_MILLIS)
        }

        assertOpen(null)
    }

    @Test
    fun `the second tap leaves the sheet open after an earlier one was closed with a tap`() {
        openTheSheetFrom(aboveTheSheet)
        settle()
        tap(aboveTheSheet)
        assertOpen(null)
        openTheSheetFrom(aboveTheSheet)

        tap(aboveTheSheet)

        assertOpen(ProbeSheet.First)
    }

    @Test
    fun `the second tap on a sheet that opens another one leaves the new one open`() {
        openTheSheetFrom(aboveTheSheet)
        settle()
        val next: Offset = centreOf(NEXT)
        tap(next)
        letPass(AT_ONCE_MILLIS)

        tap(next)

        assertOpen(ProbeSheet.Next)
    }

    @Test
    fun `the second tap on a sheet that opens another one presses nothing in the new one`() {
        animations.scaleFactor = 0f
        openTheSheetFrom(aboveTheSheet)
        settle()
        val next: Offset = centreOf(NEXT)
        tap(next)
        letPass(UNTIL_THE_SHEET_IS_UP_MILLIS)
        assertEquals(next, centreOf(LAST))

        tap(next)

        assertHandled()
    }

    @Test
    fun `a long press that starts at once is a long press`() {
        val option: Offset = openTheSheetUnderTheFinger()

        touch(MotionEvent.ACTION_DOWN, listOf(option))
        letPass(LONG_PRESS_MILLIS)
        touch(MotionEvent.ACTION_UP, listOf(option))

        assertHandled("long press")
    }

    @Test
    fun `a slow press that starts at once is a press`() {
        val spot: Offset = aboveTheSheet
        openTheSheetFrom(spot)

        touch(MotionEvent.ACTION_DOWN, listOf(spot))
        letPass(LONG_PRESS_MILLIS)
        touch(MotionEvent.ACTION_UP, listOf(spot))

        assertOpen(null)
    }

    @Test
    fun `a quick swipe down that starts at once closes the sheet`() {
        val option: Offset = openTheSheetUnderTheFinger()

        touch(MotionEvent.ACTION_DOWN, listOf(option))
        SWIPE_DOWN.forEach { travel: Float ->
            letPass(FRAME_MILLIS)
            touch(MotionEvent.ACTION_MOVE, listOf(option + Offset(x = 0f, y = travel)))
        }
        touch(MotionEvent.ACTION_UP, listOf(option + Offset(x = 0f, y = SWIPE_DOWN.last())))

        assertOpen(null)
    }

    @Test
    fun `a finger beside the one that repeats its tap is heard`() {
        val option: Offset = openTheSheetUnderTheFinger()
        val next: Offset = centreOf(NEXT)

        touch(MotionEvent.ACTION_DOWN, listOf(option))
        touch(SECOND_FINGER_DOWN, listOf(option, next))
        touch(SECOND_FINGER_UP, listOf(option, next))
        touch(MotionEvent.ACTION_UP, listOf(option))

        assertOpen(ProbeSheet.Next)
    }

    @Test
    fun `a finger that stays after the one that repeats its tap is heard`() {
        val option: Offset = openTheSheetUnderTheFinger()
        val next: Offset = centreOf(NEXT)

        touch(MotionEvent.ACTION_DOWN, listOf(option))
        touch(SECOND_FINGER_DOWN, listOf(option, next))
        touch(MotionEvent.ACTION_POINTER_UP, listOf(option, next))
        touch(MotionEvent.ACTION_UP, listOf(next), firstId = 1)

        assertOpen(ProbeSheet.Next)
    }

    @Test
    fun `what TalkBack activates at once outside the sheet closes it`() {
        openTheSheetFrom(aboveTheSheet)

        composeRule.onNode(hasContentDescription("Close sheet")).performSemanticsAction(SemanticsActions.OnClick)

        assertOpen(null)
    }

    @Test
    fun `a key pressed at once on an option is heard`() {
        openTheSheetUnderTheFinger()

        composeRule.onNodeWithTag(OPTION).performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.onNodeWithTag(OPTION).performKeyInput { pressKey(Key.Enter) }

        assertHandled(OPTION)
    }

    @Test
    fun `Back at once closes the sheet`() {
        openTheSheetUnderTheFinger()

        val dialog: ComponentDialog = checkNotNull(ShadowDialog.getLatestDialog() as? ComponentDialog)
        composeRule.runOnUiThread { dialog.onBackPressedDispatcher.onBackPressed() }

        assertOpen(null)
    }

    private fun openTheSheetUnderTheFinger(): Offset {
        animations.scaleFactor = 0f
        openTheSheetFrom(aboveTheSheet)
        settle()
        val option: Offset = centreOf(OPTION)
        composeRule.runOnIdle { sheet = null }
        settle()
        openTheSheetFrom(option, thenWaitMillis = UNTIL_THE_SHEET_IS_UP_MILLIS)
        assertEquals(option, centreOf(OPTION))
        return option
    }

    private fun openTheSheetFrom(spot: Offset, thenWaitMillis: Long = WITHIN_A_DOUBLE_TAP_MILLIS) {
        tap(spot)
        letPass(thenWaitMillis)
        composeRule.onNode(isDialog()).assertExists()
    }

    private fun assertOpen(expected: ProbeSheet?) {
        settle()
        assertEquals(expected, sheet)
    }

    private fun assertHandled(vararg expected: String) {
        settle()
        assertEquals(expected.toList(), handled)
    }

    private fun settle() {
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(AFTER_A_DOUBLE_TAP_MILLIS)
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
    }

    private fun letPass(millis: Long) {
        val end: Long = composeRule.mainClock.currentTime + millis
        while (composeRule.mainClock.currentTime < end) {
            val step: Long = minOf(FRAME_MILLIS, end - composeRule.mainClock.currentTime)
            composeRule.mainClock.advanceTimeBy(step, ignoreFrameDuration = true)
            composeRule.waitForIdle()
        }
    }

    private fun centreOf(tag: String): Offset {
        val node: SemanticsNode = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.positionOnScreen + Offset(x = node.size.width / 2f, y = node.size.height / 2f)
    }

    private fun tap(spot: Offset) {
        touch(MotionEvent.ACTION_DOWN, listOf(spot))
        touch(MotionEvent.ACTION_UP, listOf(spot))
    }

    private fun touch(action: Int, fingers: List<Offset>, firstId: Int = 0) {
        val ids: List<PointerProperties> = fingers.indices.map { index: Int ->
            PointerProperties().apply {
                id = firstId + index
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val places: List<PointerCoords> = fingers.map { finger: Offset ->
            PointerCoords().apply {
                x = finger.x
                y = finger.y
            }
        }
        val now: Long = composeRule.mainClock.currentTime
        val event: MotionEvent = MotionEvent.obtain(
            now, now, action, fingers.size, ids.toTypedArray(), places.toTypedArray(),
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
        )
        val window: View = windowOnTop()
        composeRule.runOnUiThread { window.dispatchTouchEvent(event) }
        event.recycle()
    }

    private fun windowOnTop(): View {
        val root: RootForTest? = composeRule.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root
        return checkNotNull(root as? ViewRootForTest).view.rootView
    }

    @Composable
    private fun PageThatOpensASheet() {
        Box(modifier = Modifier.fillMaxSize().ignoreDoubleTapAcrossPages { PAGE }) {
            Box(Modifier.fillMaxSize().clickable { sheet = ProbeSheet.First })
        }
        when (sheet) {
            null -> Unit
            ProbeSheet.First -> FirstSheet()
            ProbeSheet.Next -> NextSheet()
        }
    }

    @Composable
    private fun FirstSheet() {
        LaunchedEffect(optionInteractions) {
            optionInteractions.interactions.filterIsInstance<PressInteraction>()
                .collect { press: PressInteraction -> pressesOfTheOption += press::class.simpleName }
        }

        EmmSheet(onDismissRequest = { sheet = null }) {
            Box(
                Modifier.testTag(OPTION).fillMaxWidth().height(100.dp).combinedClickable(
                    interactionSource = optionInteractions,
                    indication = null,
                    onLongClick = { handled += "long press" },
                    onClick = { handled += OPTION },
                ),
            )
            Box(Modifier.testTag(NEXT).fillMaxWidth().height(100.dp).clickable { sheet = ProbeSheet.Next })
        }
    }

    @Composable
    private fun NextSheet() {
        EmmSheet(onDismissRequest = { sheet = null }) {
            Box(Modifier.testTag(LAST).fillMaxWidth().height(100.dp).clickable { handled += LAST })
        }
    }
}

private class SwitchedAnimations : MotionDurationScale {
    override var scaleFactor: Float = 1f
}
