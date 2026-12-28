package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FAILURE: String = "Hubo un problema guardando tu data"
private const val ONE_ACCESSIBILITY_PASS_MS: Long = 100
private const val LONG_ENOUGH_TO_BE_TOLD_MS: Long = 1_000

private val tellsTheFailure: SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Error, FAILURE)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UnderlineTextFieldErrorTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var error: String? by mutableStateOf(null)
    private var failureCount: Int by mutableIntStateOf(1)

    @Test
    fun `an error turns the line danger until it leaves`() {
        render()
        assertEquals(colors.border, lineColor())

        error = FAILURE
        assertEquals(colors.danger, lineColor())

        error = null
        assertEquals(colors.border, lineColor())
    }

    @Test
    fun `a second failure in the same words leaves the field and comes back to be told again`() {
        error = FAILURE
        render()
        waitUntilTold()

        failureCount = 2
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(ONE_ACCESSIBILITY_PASS_MS)
        composeRule.onNode(hasSetTextAction()).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))

        waitUntilTold()
        composeRule.onNode(hasSetTextAction()).assert(tellsTheFailure)
    }

    @Test
    fun `an error with no failure count is told at once`() {
        render(countsFailures = false)

        error = FAILURE
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction()).assert(tellsTheFailure)
    }

    private fun waitUntilTold() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(LONG_ENOUGH_TO_BE_TOLD_MS)
        composeRule.waitForIdle()
    }

    private fun render(countsFailures: Boolean = true) {
        composeRule.setContent {
            EmmTheme {
                colors = LocalEmmColors.current
                UnderlineTextField(
                    value = "",
                    onValueChange = {},
                    error = error,
                    failureCount = if (countsFailures) failureCount else null,
                )
            }
        }
    }

    private fun lineColor(): Color {
        composeRule.waitForIdle()
        val field: PixelMap = composeRule.onNode(hasSetTextAction()).captureToImage().toPixelMap()
        val lastColumn: List<Color> = (0 until field.height).map { y: Int -> field[field.width - 1, y] }
        return lastColumn.last { color: Color -> color == colors.border || color == colors.danger }
    }
}
