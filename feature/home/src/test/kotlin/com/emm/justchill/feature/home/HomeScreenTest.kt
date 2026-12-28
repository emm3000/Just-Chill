package com.emm.justchill.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FAILED: String = "No pudimos leer tus movimientos"
private const val FIGURE: String = "S/\u00A01,157.50"
private const val SPOKEN_LINE: String = "Llevas S/"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class HomeScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val answered: HomeUiState = HomeUiState(openedOn = december(27), answer = comparedAnswer())
    private var state: HomeUiState by mutableStateOf(answered)
    private val intents: MutableList<HomeIntent> = mutableListOf()
    private var settingsOpened: Int = 0

    @Test
    fun `a month that could not be read shows no figure`() {
        render()
        composeRule.onNodeWithText("Gastaste", substring = true).assertExists()
        composeRule.onNodeWithText(FIGURE).assertExists()

        state = answered.copy(answer = null, failure = ReadFailure())

        composeRule.onNodeWithText(FAILED).assertIsDisplayed()
        composeRule.onNodeWithText("Gastaste", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("S/", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a month that could not be read shows no line`() {
        render()
        line().assertExists()

        state = answered.copy(answer = null, failure = ReadFailure())

        composeRule.onNodeWithText(FAILED).assertIsDisplayed()
        line().assertDoesNotExist()
    }

    @Test
    fun `a month still being read shows no figure`() {
        render()
        composeRule.onNodeWithText("Gastaste", substring = true).assertExists()

        state = answered.copy(answer = null)

        composeRule.onNodeWithText("Gastaste", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText(FAILED).assertDoesNotExist()
    }

    @Test
    fun `a failure can be tried again`() {
        state = answered.copy(answer = null, failure = ReadFailure())
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.RetryClicked), intents)
    }

    @Test
    fun `a failure over a month on screen keeps its figure`() {
        state = answered.copy(failure = ReadFailure())
        render()

        composeRule.onNodeWithText(FIGURE, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a failure over a month on screen can be tried again`() {
        state = answered.copy(failure = ReadFailure())
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.RetryClicked), intents)
    }

    @Test
    fun `a failure already being tried again is not asked twice`() {
        state = answered.copy(answer = null, failure = ReadFailure(isRetrying = true))
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(emptyList(), intents)
    }

    @Test
    fun `a month already being read again is not asked twice`() {
        state = answered.copy(failure = ReadFailure(isRetrying = true))
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(emptyList(), intents)
    }

    @Test
    fun `a month before with no line is not named`() {
        state = answered.copy(answer = answerOn(december(27), spend(december(3), 5_000L)))
        render()

        composeRule.onNodeWithText("1 dic", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Noviembre", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `a first day with money that came in has the pair of amounts`() {
        state = answered.copy(answer = answerOn(december(27), income(december(27), 320_000L), ledgerSize = 1L))
        render()

        composeRule.onNodeWithText("Entró", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a month with nothing that came in has no pair of amounts`() {
        state = answered.copy(answer = answerWithNothingToCompare())
        render()

        composeRule.onNodeWithText("Gastaste", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Entró", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Diferencia", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `the gear opens Ajustes`() {
        render()

        composeRule.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(1, settingsOpened)
    }

    @Test
    fun `TalkBack gets the line as one sentence`() {
        render()

        composeRule.onNodeWithContentDescription(comparedAnswer().spokenLine()).assertExists()
        composeRule.onNodeWithText("Noviembre", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Noviembre").assertDoesNotExist()
    }

    @Test
    fun `TalkBack gets the answer as one stop`() {
        render()

        val answer: List<String> = listOf("Gastaste", FIGURE, "S/\u00A0142.50 menos que hace un mes")
        composeRule.onNode(textsAre(answer)).assertExists()
    }

    @Test
    fun `the first movement ever has no pair of amounts`() {
        render()
        composeRule.onNodeWithText("Entró", substring = true).assertExists()

        state = answered.copy(answer = firstMovementAnswer())

        composeRule.onNodeWithText("Entró", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Diferencia", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the month before is named between the two dates in every month`() {
        render()

        Month.entries.forEach { month: Month ->
            val lastDay: LocalDate = YearMonth(2026, month).dates().last()
            val monthBefore: YearMonth = YearMonth(2026, month).previous()
            val answer: MonthAnswer = answerOn(lastDay, spend(monthBefore.dates().first(), 1_000L))
            state = HomeUiState(openedOn = lastDay, answer = answer)

            val name: DpRect = boundsOf(monthBefore.monthLabel())
            assertTrue(boundsOf("1 ${SpanishDateFormat.shortMonth(month)}").right < name.left, "$month")
            assertTrue(name.right < boundsOf(SpanishDateFormat.dayShortMonth(lastDay)).left, "$month")
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xxhdpi", fontScale = 1f)
    fun `the line is taller on a phone with room for it`() {
        render()

        assertEquals(168f, heightOverTheAxis().value, absoluteTolerance = 1f)
    }

    @Test
    fun `the line is shorter on the smallest phone`() {
        render()

        assertEquals(112f, heightOverTheAxis().value, absoluteTolerance = 1f)
    }

    @Test
    fun `the words of the first movement keep clear of their dot on any day`() {
        state = answered.copy(answer = firstMovementAnswer(december(1)))
        render()

        (1..31).forEach { day: Int ->
            state = answered.copy(answer = firstMovementAnswer(december(day)))

            val words: DpRect = boundsOf("Tu línea empieza aquí")
            val dotCenter: Dp = 340.dp * (day / 31f)
            val isClear: Boolean = words.right < dotCenter - 10.dp || words.left > dotCenter + 10.dp
            assertTrue(isClear && words.left >= 20.dp && words.right <= 340.dp, "day $day: $words")
        }
    }

    private fun heightOverTheAxis(): Dp = boundsOf("1 dic").top - line().getUnclippedBoundsInRoot().top

    private fun textsAre(expected: List<String>): SemanticsMatcher = SemanticsMatcher("texts are $expected") { node ->
        node.config.getOrElseNullable(SemanticsProperties.Text) { null }?.map { it.text } == expected
    }

    private fun line(): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(
        SPOKEN_LINE,
        substring = true,
    )

    private fun boundsOf(text: String): DpRect =
        composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun render() {
        composeRule.setContent {
            EmmTheme {
                HomeScreen(state = state, onIntent = { intents += it }, onOpenSettings = { settingsOpened++ })
            }
        }
        composeRule.waitForIdle()
    }
}
