package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.pressBackOnTheSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val HANDLE: String = "handle"
private const val TITLE: String = "title"
private const val OPTION: String = "option"
private const val LIST: String = "list"
private const val FIRST_ROW: String = "first row"

private const val FRAME_MILLIS: Long = 16
private const val HALFWAY_MILLIS: Long = 100
private const val LATE_ON_THE_WAY_UP_MILLIS: Long = 250
private const val FALLING_MILLIS: Long = 96
private const val SETTLED_MILLIS: Long = 3_000
private const val STEPS: Int = 8

private val FRAMES_BETWEEN_TOUCHES: List<Int> = (0..13).toList()
private val MOMENTS_ON_THE_WAY_UP: List<Long> = listOf(100, 150, 200, 300, 400)

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class DragOnARisingSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var isOpen: Boolean by mutableStateOf(false)
    private var isDismissible: Boolean by mutableStateOf(true)
    private var isUp: Boolean by mutableStateOf(false)
    private var dismissed: Int = 0
    private val pressed: MutableList<String> = mutableListOf()

    @Test
    fun `a drag down from the title of a rising sheet closes it`() {
        assertADragClosesTheSheetFrom(TITLE)
    }

    @Test
    fun `a drag down from an option of a rising sheet closes it and presses nothing`() {
        assertADragClosesTheSheetFrom(OPTION)
        assertEquals(emptyList(), pressed)
    }

    @Test
    fun `a drag down from the list of a rising sheet closes it`() {
        assertADragClosesTheSheetFrom(LIST)
    }

    @Test
    fun `a drag down from the handle of a rising sheet closes it`() {
        assertADragClosesTheSheetFrom(HANDLE)
    }

    @Test
    fun `a rising sheet goes where the finger takes it and waits there`() {
        render()
        listOf(TITLE, LIST, HANDLE).forEach { place: String ->
            openAndWait(HALFWAY_MILLIS)

            node(place).pullDown(by = 40.dp)
            val held: Dp = topOf(TITLE)
            letPass(SETTLED_MILLIS)
            assertEquals(held, topOf(TITLE), "held by the $place")

            node(place).performTouchInput { moveBy(Offset(x = 0f, y = 30.dp.toPx())) }
            composeRule.waitForIdle()
            assertEquals((held + 30.dp).value, topOf(TITLE).value, absoluteTolerance = 1f, message = "by the $place")

            node(place).performTouchInput { cancel() }
            letPass(SETTLED_MILLIS)
        }
    }

    @Test
    fun `a sheet let go near the top comes up and is up`() {
        render()
        openAndWait(SETTLED_MILLIS)
        val top: Dp = topOf(TITLE)
        composeRule.runOnIdle { isOpen = false }
        letPass(SETTLED_MILLIS)
        openAndWait(LATE_ON_THE_WAY_UP_MILLIS)

        node(TITLE).pullDown(by = 30.dp)
        letPass(SETTLED_MILLIS)
        assertFalse(isUp)
        node(TITLE).performTouchInput { up() }
        letPass(SETTLED_MILLIS)

        assertEquals(top, topOf(TITLE))
        assertTrue(isUp)
        assertEquals(0, dismissed)
    }

    @Test
    fun `a drag that the system cancels leaves the sheet open`() {
        render()
        openAndWait(LATE_ON_THE_WAY_UP_MILLIS)

        node(TITLE).pullDown(by = 40.dp)
        node(TITLE).performTouchInput { cancel() }
        letPass(SETTLED_MILLIS)

        assertTrue(isUp)
        assertEquals(0, dismissed)
    }

    @Test
    fun `a swipe up on a rising sheet does not stop it`() {
        render()
        openAndWait(HALFWAY_MILLIS)

        node(TITLE).performTouchInput {
            down(center)
            repeat(STEPS) { moveBy(Offset(x = 0f, y = -5.dp.toPx()), delayMillis = FRAME_MILLIS) }
        }
        letPass(SETTLED_MILLIS)

        assertTrue(isUp)
    }

    @Test
    fun `a list scrolls in a rising sheet and in one that is up`() {
        render()
        listOf(LATE_ON_THE_WAY_UP_MILLIS, SETTLED_MILLIS).forEach { millis: Long ->
            openAndWait(millis)

            node(LIST).performTouchInput {
                down(center)
                repeat(STEPS) { moveBy(Offset(x = 0f, y = -10.dp.toPx()), delayMillis = FRAME_MILLIS) }
                up()
            }
            letPass(SETTLED_MILLIS)

            assertTrue(topOf(FIRST_ROW) < topOf(LIST), "$millis ms after it opened")
            assertEquals(0, dismissed)
            composeRule.runOnIdle { isOpen = false }
            letPass(SETTLED_MILLIS)
        }
    }

    @Test
    fun `a sheet that cannot be dismissed comes up under a drag`() {
        isDismissible = false
        render()
        openAndWait(HALFWAY_MILLIS)

        node(TITLE).pullDown(by = 200.dp)
        letPass(SETTLED_MILLIS)

        assertTrue(isUp)
        assertEquals(0, dismissed)
    }

    @Test
    fun `a drag does not cut short a sheet that is closing`() {
        render()
        openAndWait(LATE_ON_THE_WAY_UP_MILLIS)
        composeRule.onNode(hasContentDescription("Cerrar hoja")).performSemanticsAction(SemanticsActions.OnClick)
        letPass(2 * FRAME_MILLIS)

        node(TITLE).pullDown(by = 30.dp)
        letPass(SETTLED_MILLIS)

        assertEquals(1, dismissed)
    }

    @Test
    fun `two quick swipes on a rising sheet close it once`() {
        assertClosedOnceBy { place: String ->
            node(place).performTouchInput {
                down(center)
                repeat(3) { moveBy(Offset(x = 0f, y = 30.dp.toPx()), delayMillis = FRAME_MILLIS) }
                up()
            }
        }
    }

    @Test
    fun `a tap outside a falling sheet closes it once`() {
        assertClosedOnceBy {
            composeRule.onNode(hasContentDescription("Cerrar hoja")).performSemanticsAction(SemanticsActions.OnClick)
        }
    }

    @Test
    fun `a finger takes a sheet that is on its way back up`() {
        render()
        listOf(TITLE, LIST, HANDLE).forEach { place: String ->
            openAndWait(LATE_ON_THE_WAY_UP_MILLIS)
            node(place).pullDown(by = 60.dp)
            letPass(SETTLED_MILLIS)
            node(place).performTouchInput { up() }
            letPass(2 * FRAME_MILLIS)

            node(place).pullDown(by = 40.dp)
            val held: Dp = topOf(TITLE)
            letPass(SETTLED_MILLIS)

            assertEquals(held, topOf(TITLE), "held by the $place")
            assertEquals(0, dismissed)
            node(place).performTouchInput { up() }
            composeRule.runOnIdle { isOpen = false }
            letPass(SETTLED_MILLIS)
        }
    }

    @Test
    fun `a held sheet comes up when it can no longer be dismissed`() {
        render()
        listOf(TITLE, LIST, HANDLE).forEach { place: String ->
            openAndWait(HALFWAY_MILLIS)
            node(place).pullDown(by = 40.dp)

            composeRule.runOnIdle { isDismissible = false }
            letPass(2 * FRAME_MILLIS)
            node(TITLE).performTouchInput { moveBy(Offset(x = 0f, y = 10.dp.toPx())) }
            letPass(SETTLED_MILLIS)

            assertTrue(isUp, "held by the $place")
            node(TITLE).performTouchInput { up() }
            closeForTheNext()
        }
    }

    @Test
    fun `a swipe that goes on when the sheet can no longer be dismissed does not close it`() {
        render()
        listOf(TITLE, LIST, HANDLE).forEach { place: String ->
            openAndWait(HALFWAY_MILLIS)
            node(place).pullDown(by = 40.dp)

            composeRule.runOnIdle { isDismissible = false }
            letPass(FRAME_MILLIS)
            node(TITLE).performTouchInput {
                repeat(3) { moveBy(Offset(x = 0f, y = 30.dp.toPx()), delayMillis = FRAME_MILLIS) }
                up()
            }
            letPass(SETTLED_MILLIS)

            assertTrue(isUp, "swiped by the $place")
            assertEquals(0, dismissed)
            closeForTheNext()
        }
    }

    @Test
    fun `a rising sheet closed from outside still closes when it can no longer be dismissed`() {
        render()
        openAndWait(LATE_ON_THE_WAY_UP_MILLIS)
        composeRule.onNode(hasContentDescription("Cerrar hoja")).performSemanticsAction(SemanticsActions.OnClick)
        letPass(FRAME_MILLIS)

        composeRule.runOnIdle { isDismissible = false }
        letPass(SETTLED_MILLIS)

        assertEquals(1, dismissed)
    }

    @Test
    fun `a held sheet closed from outside does not come back with a swipe up`() {
        render()
        openAndWait(LATE_ON_THE_WAY_UP_MILLIS)
        node(TITLE).pullDown(by = 30.dp)
        composeRule.onNode(hasContentDescription("Cerrar hoja")).performSemanticsAction(SemanticsActions.OnClick)
        letPass(2 * FRAME_MILLIS)

        node(TITLE).performTouchInput {
            repeat(3) { moveBy(Offset(x = 0f, y = -20.dp.toPx()), delayMillis = FRAME_MILLIS) }
            up()
        }
        letPass(SETTLED_MILLIS)

        assertEquals(1, dismissed)
    }

    @Test
    fun `a held sheet closed from outside closes once when the finger goes on down`() {
        assertAHeldSheetClosesOnceWith {
            composeRule.onNode(hasContentDescription("Cerrar hoja")).performSemanticsAction(SemanticsActions.OnClick)
        }
    }

    @Test
    fun `a held sheet closed with Back closes once when the finger goes on down`() {
        assertAHeldSheetClosesOnceWith { composeRule.runOnUiThread(::pressBackOnTheSheet) }
    }

    @Test
    fun `a slow touch on the list of a falling sheet does not bring it back`() {
        render()
        openAndWait(LATE_ON_THE_WAY_UP_MILLIS)
        node(LIST).pullDown(by = 60.dp)
        node(LIST).performTouchInput { up() }
        letPass(FALLING_MILLIS)

        node(LIST).performTouchInput {
            down(center)
            repeat(2) { moveBy(Offset(x = 0f, y = 12.dp.toPx()), delayMillis = FRAME_MILLIS) }
            advanceEventTime(3 * FRAME_MILLIS)
            up()
        }
        letPass(SETTLED_MILLIS)

        assertEquals(1, dismissed)
    }

    @Test
    fun `an option of a sheet that cannot be dismissed is pressed by a finger that slips down`() {
        isDismissible = false
        render()
        openAndWait(LATE_ON_THE_WAY_UP_MILLIS)

        node(OPTION).performTouchInput {
            down(topCenter + Offset(x = 0f, y = 5.dp.toPx()))
            repeat(3) { moveBy(Offset(x = 0f, y = 10.dp.toPx()), delayMillis = FRAME_MILLIS) }
            up()
        }
        letPass(SETTLED_MILLIS)

        assertEquals(listOf(OPTION), pressed)
    }

    @Test
    fun `a sheet just let go comes up when it can no longer be dismissed`() {
        render()
        listOf(TITLE, LIST, HANDLE).forEach { place: String ->
            FRAMES_BETWEEN_TOUCHES.forEach { frames: Int ->
                openAndWait(LATE_ON_THE_WAY_UP_MILLIS)
                node(place).pullDown(by = 60.dp)
                letPass(SETTLED_MILLIS)
                node(place).performTouchInput { up() }
                letPass(frames * FRAME_MILLIS)

                composeRule.runOnIdle { isDismissible = false }
                letPass(SETTLED_MILLIS)

                assertTrue(isUp, "$frames frames after the $place was let go")
                assertEquals(0, dismissed)
                closeForTheNext()
            }
        }
    }

    private fun assertAHeldSheetClosesOnceWith(close: () -> Unit) {
        render()
        listOf(TITLE, HANDLE).forEach { place: String ->
            FRAMES_BETWEEN_TOUCHES.forEach { frames: Int ->
                openAndWait(LATE_ON_THE_WAY_UP_MILLIS)
                val dismissedBefore: Int = dismissed
                node(place).pullDown(by = 30.dp)
                close()
                letPass(frames * FRAME_MILLIS)

                if (isOpen) {
                    node(place).performTouchInput {
                        repeat(3) { moveBy(Offset(x = 0f, y = 15.dp.toPx()), delayMillis = FRAME_MILLIS) }
                        up()
                    }
                }
                letPass(SETTLED_MILLIS)

                assertEquals(dismissedBefore + 1, dismissed, "held by the $place, $frames frames after it was closed")
                closeForTheNext()
            }
        }
    }

    private fun assertClosedOnceBy(secondTouch: (place: String) -> Unit) {
        render()
        listOf(TITLE, LIST, HANDLE).forEach { place: String ->
            listOf(HALFWAY_MILLIS, LATE_ON_THE_WAY_UP_MILLIS).forEach { millis: Long ->
                FRAMES_BETWEEN_TOUCHES.forEach { frames: Int ->
                    openAndWait(millis)
                    val dismissedBefore: Int = dismissed
                    node(place).pullDown(by = 120.dp)
                    node(place).performTouchInput { up() }
                    letPass(frames * FRAME_MILLIS)

                    if (isOpen) secondTouch(place)
                    letPass(SETTLED_MILLIS)

                    val case: String = "$place, $millis ms after it opened, $frames frames after the lift"
                    assertEquals(dismissedBefore + 1, dismissed, case)
                    closeForTheNext()
                }
            }
        }
    }

    private fun closeForTheNext() {
        composeRule.runOnIdle {
            isOpen = false
            isDismissible = true
        }
        letPass(SETTLED_MILLIS)
    }

    private fun assertADragClosesTheSheetFrom(tag: String) {
        render()
        MOMENTS_ON_THE_WAY_UP.forEach { millis: Long ->
            openAndWait(millis)
            val dismissedBefore: Int = dismissed

            node(tag).pullDown(by = 200.dp)
            node(tag).performTouchInput { up() }
            letPass(SETTLED_MILLIS)

            assertEquals(dismissedBefore + 1, dismissed, "from $tag, $millis ms after it opened")
        }
    }

    private fun openAndWait(millis: Long) {
        composeRule.runOnIdle { isOpen = true }
        letPass(millis)
    }

    private fun letPass(millis: Long) {
        repeat((millis / FRAME_MILLIS).toInt()) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()
        }
    }

    private fun SemanticsNodeInteraction.pullDown(by: Dp) {
        performTouchInput { down(center) }
        repeat(STEPS) {
            performTouchInput { moveBy(Offset(x = 0f, y = by.toPx() / STEPS), delayMillis = FRAME_MILLIS) }
            composeRule.waitForIdle()
        }
    }

    private fun topOf(place: String): Dp = node(place).getUnclippedBoundsInRoot().top

    private fun node(place: String): SemanticsNodeInteraction = when (place) {
        HANDLE -> composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
        else -> composeRule.onNodeWithTag(place)
    }

    private fun render() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { EmmTheme { if (isOpen) Sheet() } }
    }

    @Composable
    private fun Sheet() {
        EmmSheet(
            onDismissRequest = {
                dismissed++
                isOpen = false
            },
            isDismissible = isDismissible,
        ) {
            val hasArrived: Boolean = this.isUp
            SideEffect { this@DragOnARisingSheetTest.isUp = hasArrived }
            Box(modifier = Modifier.testTag(TITLE).fillMaxWidth().height(60.dp))
            Box(modifier = Modifier.testTag(OPTION).fillMaxWidth().height(60.dp).clickable { pressed += OPTION })
            Column(modifier = Modifier.testTag(LIST).height(180.dp).verticalScroll(rememberScrollState())) {
                Box(modifier = Modifier.testTag(FIRST_ROW).fillMaxWidth().requiredHeight(100.dp))
                Box(modifier = Modifier.fillMaxWidth().requiredHeight(400.dp))
            }
        }
    }
}
