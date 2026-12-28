package com.emm.justchill.feature.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val NOTICEABLE_WAIT_MS: Long = 400L

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class HomeStatesTest(private val theme: String) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors

    @Test
    fun `a month against the month before is whole`() {
        render(HomeUiState(openedOn = december(27), answer = comparedAnswer()))

        assertWhole(
            "Diciembre",
            "Gastaste",
            "S/\u00A01,157.50",
            "S/\u00A0142.50 menos que hace un mes",
            "1 dic",
            "Noviembre",
            "31 dic",
            "Entró",
            "+S/\u00A03,200.00",
            "Diferencia",
            "+S/\u00A02,042.50",
        )
    }

    @Test
    fun `a month with nothing to compare is whole`() {
        render(HomeUiState(openedOn = december(27), answer = answerWithNothingToCompare()))

        assertWhole("S/\u00A062.00", "En lo que va de diciembre", "1 dic", "31 dic", "−S/\u00A062.00")
    }

    @Test
    fun `the first movement ever is whole`() {
        render(HomeUiState(openedOn = december(27), answer = firstMovementAnswer()))

        assertWhole("S/\u00A012.00", "Contando desde el 27 de diciembre", "Tu línea empieza aquí", "1 dic", "31 dic")
    }

    @Test
    fun `amounts of seven digits are whole`() {
        val answer: MonthAnswer = answerOn(
            december(27),
            spend(november(2), 1L),
            income(december(3), 999_999_999L),
            spend(december(4), 999_999_998L),
        )
        render(HomeUiState(openedOn = december(27), answer = answer))

        assertWhole(
            "S/\u00A09,999,999.98",
            "S/\u00A09,999,999.97 más que hace un mes",
            "+S/\u00A09,999,999.99",
            "+S/\u00A00.01",
        )
    }

    @Test
    fun `a month that could not be read is whole`() {
        render(HomeUiState(openedOn = december(27), hasReadFailed = true))

        assertWhole("Diciembre", "No pudimos leer tus movimientos", "Reintentar")
    }

    @Test
    fun `a month that could not be read again is whole`() {
        render(
            HomeUiState(openedOn = december(27), answer = comparedAnswer(), hasReadFailed = true),
        )

        assertWhole(
            "Puede que falte lo último",
            "No pudimos volver a leer tus movimientos.",
            "Reintentar",
            "S/\u00A01,157.50",
        )
    }

    @Test
    fun `a month that takes long to read says so`() {
        composeRule.mainClock.autoAdvance = false
        render(HomeUiState(openedOn = december(27)))

        composeRule.mainClock.advanceTimeBy(NOTICEABLE_WAIT_MS)

        assertWhole("Diciembre")
        composeRule.onNodeWithContentDescription("Cargando").assertIsDisplayed()
    }

    @Test
    fun `the lines are drawn in the inks of the theme`() {
        render(HomeUiState(openedOn = december(27), answer = comparedAnswer()))

        val drawn: Set<Color> = colorsOverTheAxis()
        assertTrue(colors.accentInk in drawn, "the line of the month")
        assertTrue(colors.borderFocus in drawn, "the line of the month before")
        assertEquals(theme == LIGHT, colors.accentArea in drawn, "the ground under the line")
    }

    private fun colorsOverTheAxis(): Set<Color> {
        val line: SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(comparedAnswer().spokenLine())
        val axis: SemanticsNodeInteraction = composeRule.onNodeWithText("1 dic", useUnmergedTree = true)
        val bottom: Float = axis.fetchSemanticsNode().positionInRoot.y - line.fetchSemanticsNode().positionInRoot.y
        val pixels: PixelMap = line.captureToImage().toPixelMap()
        return (0 until bottom.toInt() step 2)
            .flatMap { y: Int -> (0 until pixels.width step 2).map { x: Int -> pixels[x, y] } }
            .toSet()
    }

    private fun assertWhole(vararg expected: String) {
        val texts: SemanticsNodeInteractionCollection =
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
                useUnmergedTree = true,
            )
        val shown: List<String> = texts.fetchSemanticsNodes().map(::textOf)

        assertEquals(emptyList(), expected.toList() - shown.toSet(), "of $shown")
        shown.forEachIndexed { index: Int, text: String ->
            assertFalse(texts[index].isTextCut() || texts[index].isWordBroken(), text)
        }
    }

    private fun textOf(node: SemanticsNode): String =
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(separator = "")

    private fun render(state: HomeUiState) {
        composeRule.setContent {
            EmmTheme(isDark = theme == DARK) {
                colors = LocalEmmColors.current
                HomeScreen(state = state, onIntent = {}, onOpenSettings = {})
            }
        }
        composeRule.waitForIdle()
    }

    companion object {
        private const val DARK: String = "Oscuro"
        private const val LIGHT: String = "Claro"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<String> = listOf(DARK, LIGHT)
    }
}
