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
private const val SETTLED_MILLIS: Long = 3_000
private const val STEPS: Int = 8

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
