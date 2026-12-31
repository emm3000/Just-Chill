package com.emm.justchill.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val NOTICEABLE_WAIT_MS: Long = 400L
private const val HINT: String = "Debajo de cada día, lo que gastaste. Toca uno para ir a él."

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class MonthSheetTest(private val theme: String) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var state: HomeUiState by mutableStateOf(openOn(comparedPage()))
    private val intents: MutableList<HomeIntent> = mutableListOf()

    @Test
    fun `the open month is whole`() {
        render()

        listOf("Diciembre 2026", "Dic", "777", "31", "350", HINT).forEach(composeRule::assertShownWithNoTextCut)
        inSheet(hasText(HINT)).assertIsDisplayed()
    }

    @Test
    fun `a month of six weeks fits`() {
        val august = YearMonth(2026, Month.AUGUST)
        val days: List<TransactionWithCategory> =
            august.dates().map { date: LocalDate -> spend(date, 99_900L * date.day) }
        state = openOn(closedPage(*days.toTypedArray(), month = august))
        render()

        composeRule.assertShownWithNoTextCut("999")
        composeRule.assertShownWithNoTextCut("31k")
        inSheet(hasContentDescription("lunes 31 de agosto", substring = true)).assertIsDisplayed()
        inSheet(hasText(HINT)).assertIsDisplayed()
    }

    @Test
    fun `the widest amounts are whole under their day`() {
        val widest: List<Pair<Long, String>> = listOf(
            40L to "<1",
            88_800L to "888",
            880_000L to "8.8k",
            88_800_000L to "888k",
            880_000_000L to "8.8M",
        )
        val days: List<TransactionWithCategory> =
            widest.mapIndexed { index: Int, [cents: Long, _: String] -> spend(december(index + 1), cents) }
        state = openOn(pageOn(december(27), *days.toTypedArray()))
        render()

        widest.forEach { [_: Long, shown: String] -> composeRule.assertShownWithNoTextCut(shown) }
    }

    @Test
    fun `no day is tinted by what was spent in it`() {
        render()

        val much: Set<Color> = groundOf(day("jueves 24 de diciembre"))
        val little: Set<Color> = groundOf(day("domingo 27 de diciembre"))

        assertEquals(setOf(colors.surface1), much)
        assertEquals(much, little)
    }

    @Test
    fun `a day with a movement can be pressed`() {
        render()

        day("jueves 24 de diciembre, gastaste S/\u00A0777.00").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.DayPicked(december(24))), intents)
    }

    @Test
    fun `a day when money only came in can be pressed`() {
        render()

        day("martes 15 de diciembre, no gastaste nada").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.DayPicked(december(15))), intents)
    }

    @Test
    fun `a day after today with a movement can be pressed`() {
        state = openOn(pageOn(december(27), spend(december(28), 900L)))
        render()

        day("lunes 28 de diciembre, gastaste S/\u00A09.00").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.DayPicked(december(28))), intents)
    }

    @Test
    fun `a day with nothing is not a button`() {
        render()

        assertNotAButton(day("miércoles 23 de diciembre, nada anotado"))
    }

    @Test
    fun `a day still to come is not a button`() {
        render()

        assertNotAButton(day("jueves 31 de diciembre"))
    }

    @Test
    fun `a day can be pressed on the least width a finger needs`() {
        render()

        val bounds = day("jueves 24 de diciembre").getUnclippedBoundsInRoot()
        assertTrue(bounds.width >= 47.9.dp && bounds.height >= 48.dp, "${bounds.width} x ${bounds.height}")
    }

    @Test
    fun `the week begins on Monday`() {
        render()

        assertEquals(leftOf("lunes 7 de diciembre"), leftOf("lunes 14 de diciembre"))
        assertTrue(leftOf("lunes 7 de diciembre") < leftOf("martes 1 de diciembre"))
        assertTrue(leftOf("sábado 5 de diciembre") < leftOf("domingo 6 de diciembre"))
    }

    @Test
    fun `the month keeps its place when its weeks change`() {
        val fourWeeks: HomePage.Read = pageOf(YearMonth(2027, Month.FEBRUARY))
        val sixWeeks: HomePage.Read = pageOf(YearMonth(2027, Month.MAY))
        state = openOn(fourWeeks)
        render()
        val before: Dp = topOf(hasText("Febrero 2027"))

        state = openOn(sixWeeks)

        assertEquals(before, topOf(hasText("Mayo 2027")))
    }

    @Test
    fun `the month shown is the chosen one`() {
        render()

        monthChip("Diciembre 2026").assertIsSelected()
        monthChip("Noviembre 2026").assertIsNotSelected()
        inSheet(isHeading() and hasText("Diciembre 2026")).assertExists()
    }

    @Test
    fun `a month can be picked`() {
        render()

        monthChip("Noviembre 2026").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.MonthPicked(NOVEMBER)), intents)
    }

    @Test
    fun `the row of months opens on the one shown`() {
        val old = YearMonth(2024, Month.JUNE)
        val page: HomePage.Read = closedPage(
            spend(LocalDate(2021, Month.JANUARY, 1), 100L),
            spend(LocalDate(2024, Month.JUNE, 1), 100L),
            month = old,
        )
        state = openOn(page)
        render()

        monthChip("Junio 2024").assertIsDisplayed()
        composeRule.assertShownWithNoTextCut("Jun 2024")
    }

    @Test
    fun `a month with nothing says so in place of the hint`() {
        state = openOn(closedPage(spend(december(1), 100L)))
        render()

        composeRule.assertShownWithNoTextCut("No anotaste nada en noviembre")
        composeRule.onNodeWithText(HINT).assertDoesNotExist()
    }

    @Test
    fun `a month that takes long to read says so`() {
        composeRule.mainClock.autoAdvance = false
        state = state.copy(month = NOVEMBER)
        render()

        composeRule.mainClock.advanceTimeBy(NOTICEABLE_WAIT_MS)

        inSheet(hasContentDescription("Cargando")).assertExists()
        composeRule.onNodeWithText(HINT).assertDoesNotExist()
    }

    @Test
    fun `a month that could not be read can be tried again`() {
        state = state.copy(month = NOVEMBER, hasFailedRead = true)
        render()

        inSheet(hasText("No pudimos leer este mes")).assertIsDisplayed()
        inSheet(hasText("Reintentar") and hasClickAction()).performScrollTo().performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.RetryClicked), intents)
    }

    @Test
    fun `another month can be picked over a failure`() {
        state = state.copy(month = NOVEMBER, hasFailedRead = true)
        render()

        monthChip("Diciembre 2026").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.MonthPicked(DECEMBER)), intents)
    }

    @Test
    fun `a month that could not be read again keeps its days under the notice`() {
        state = state.copy(hasFailedRead = true)
        render()

        inSheet(hasText("Puede que falte lo último")).assertIsDisplayed()
        day("jueves 24 de diciembre").performScrollTo().assertIsDisplayed()
    }

    private fun openOn(page: HomePage.Read): HomeUiState = stateOf(page, isMonthSheetOpen = true)

    private fun pageOf(month: YearMonth): HomePage.Read =
        closedPage(spend(month.dates().first(), 100L), month = month, today = LocalDate(2027, Month.JUNE, 1))

    private fun inSheet(matcher: SemanticsMatcher): SemanticsNodeInteraction =
        composeRule.onNode(hasAnyAncestor(isDialog()) and matcher)

    private fun day(spoken: String): SemanticsNodeInteraction = inSheet(hasContentDescription(spoken, substring = true))

    private fun monthChip(spoken: String): SemanticsNodeInteraction =
        inSheet(hasContentDescription(spoken) and hasClickAction())

    private fun topOf(matcher: SemanticsMatcher): Dp = inSheet(matcher).getUnclippedBoundsInRoot().top

    private fun leftOf(spoken: String): Dp = day(spoken).getUnclippedBoundsInRoot().left

    private fun assertNotAButton(day: SemanticsNodeInteraction) {
        day.assertIsDisplayed().assert(!hasClickAction()).performTouchInput { click() }
        assertEquals(emptyList(), intents)
    }

    private fun groundOf(day: SemanticsNodeInteraction): Set<Color> {
        val pixels: PixelMap = day.captureToImage().toPixelMap()
        val besideTheNumber: Int = pixels.width / 8
        return (pixels.height / 3..pixels.height * 2 / 3).map { y: Int -> pixels[besideTheNumber, y] }.toSet()
    }

    private fun render() {
        composeRule.setContent {
            EmmTheme(isDark = theme == DARK) {
                colors = LocalEmmColors.current
                HomeScreen(
                    state = state,
                    onIntent = { intents += it },
                    onOpenSearch = {},
                    onOpenSettings = {},
                    onOpenTransaction = {},
                    onOpenLimitPad = {},
                    onBringCopy = {},
                    onOpenDriveCopy = {},
                )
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
