package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.hasPixelOf
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val NOT_SAVED: String = "No se guardó. Toca la categoría otra vez"
private const val NOT_READ: String = "No pudimos leer tus movimientos"
private const val LINE: String = "line"
private const val FRAME_MS: Long = 50
private const val FRAMES_IN_A_SECOND: Int = 20

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class FailureLineTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var message: String? by mutableStateOf(null)
    private var failureCount: Int by mutableIntStateOf(0)
    private var unrelated: Int by mutableIntStateOf(0)

    @Test
    fun `with no failure the line takes no room`() {
        render()

        line().assertHeightIsEqualTo(0.dp)
        fail(NOT_SAVED)
        assertTrue(line().fetchSemanticsNode().size.height > 0)
    }

    @Test
    fun `a failure is written in danger in both themes`() {
        render()
        fail(NOT_SAVED)

        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            assertTrue(line().hasPixelOf(colors.danger), "dark is $dark")
        }
    }

    @Test
    fun `the place of the failure is announced from the start`() {
        render()

        line().assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `a failure is told once when it appears`() {
        render()

        fail(NOT_SAVED)

        assertEquals(listOf(null, NOT_SAVED), toldInTheNextSecond())
    }

    @Test
    fun `a recomposition does not tell the failure again`() {
        render()
        fail(NOT_SAVED)
        toldInTheNextSecond()

        unrelated++

        assertEquals(listOf<String?>(NOT_SAVED), toldInTheNextSecond())
    }

    @Test
    fun `a second failure in the same words is told again`() {
        render()
        fail(NOT_SAVED)
        toldInTheNextSecond()

        fail(NOT_SAVED)

        assertEquals(listOf(null, NOT_SAVED), toldInTheNextSecond())
    }

    @Test
    fun `a failure in other words replaces the one before`() {
        render()
        fail(NOT_SAVED)
        toldInTheNextSecond()

        fail(NOT_READ)

        assertEquals(listOf(null, NOT_READ), toldInTheNextSecond())
    }

    @Test
    fun `the words stay on screen while they are told again`() {
        render()
        fail(NOT_SAVED)
        toldInTheNextSecond()

        fail(NOT_SAVED)
        composeRule.mainClock.advanceTimeBy(FRAME_MS)

        composeRule.onNodeWithText(NOT_SAVED, useUnmergedTree = true).assertIsDisplayed()
        assertTrue(line().hasPixelOf(colors.danger))
    }

    @Test
    fun `a failure that is gone is not told`() {
        render()
        fail(NOT_SAVED)
        toldInTheNextSecond()

        message = null
        composeRule.waitForIdle()

        assertEquals(listOf<String?>(null), toldInTheNextSecond())
        line().assertHeightIsEqualTo(0.dp)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a long failure is whole at font scale 1_3`() {
        render()
        fail(NOT_SAVED)

        val text: SemanticsNodeInteraction = composeRule.onNodeWithText(NOT_SAVED, useUnmergedTree = true)
        assertFalse(text.isTextCut() || text.isWordBroken())
    }

    private fun fail(words: String) {
        message = words
        failureCount++
        composeRule.waitForIdle()
    }

    private fun toldInTheNextSecond(): List<String?> {
        val told: MutableList<String?> = mutableListOf(told())
        repeat(FRAMES_IN_A_SECOND) {
            composeRule.mainClock.advanceTimeBy(FRAME_MS)
            val now: String? = told()
            if (now != told.last()) told += now
        }
        return told
    }

    private fun told(): String? =
        line().fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.single()

    private fun line(): SemanticsNodeInteraction = composeRule.onNodeWithTag(LINE)

    private fun render() {
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                FailureLine(
                    message = message,
                    failureCount = failureCount,
                    modifier = Modifier.testTag(LINE).layoutId(unrelated),
                )
            }
        }
        composeRule.waitForIdle()
    }
}
