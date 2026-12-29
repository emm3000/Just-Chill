package com.emm.justchill.feature.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.TagHue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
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
        render(HomeUiState(today = december(27), lastRead = comparedPage()))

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
            "Hoy",
            "S/\u00A030.50",
            "Comida",
            "Efectivo",
            "Jueves 24",
            "S/\u00A0777.00",
            "Martes 15",
            "Sueldo",
            "Miércoles 2",
            "S/\u00A0350.00",
        )
    }

    @Test
    fun `a month with nothing to compare is whole`() {
        render(HomeUiState(today = december(27), lastRead = pageWithNothingToCompare()))

        assertWhole("S/\u00A062.00", "En lo que va de diciembre", "1 dic", "31 dic")
    }

    @Test
    fun `the first movement ever is whole`() {
        render(HomeUiState(today = december(27), lastRead = firstMovementPage()))

        assertWhole("S/\u00A012.00", "Contando desde el 27 de diciembre", "Tu línea empieza aquí", "1 dic", "31 dic")
    }

    @Test
    fun `a month with a limit is whole`() {
        render(stateOf(comparedPage(limit = Money(180_000L))))

        assertWhole(
            "Te quedan",
            "S/\u00A0642.50",
            "S/\u00A0128.50 por día hasta el 31",
            "Límite S/\u00A01,800",
            "1 dic",
            "31 dic",
            "Gastaste",
            "S/\u00A01,157.50",
            "Entró",
            "+S/\u00A03,200.00",
        )
    }

    @Test
    fun `a month over its limit is whole`() {
        render(stateOf(comparedPage(limit = Money(110_000L))))

        assertWhole(
            "Te pasaste",
            "S/\u00A057.50",
            "Gastaste S/\u00A01,157.50 de S/\u00A01,100",
            "Límite S/\u00A01,100",
        )
    }

    @Test
    fun `the first day of a month with a limit is whole`() {
        val newYear = LocalDate(2027, Month.JANUARY, 1)
        render(stateOf(pageOn(newYear, limit = Money(180_000L))))

        assertWhole(
            "Te quedan",
            "S/\u00A01,800.00",
            "S/\u00A058.06 por día hasta el 31",
            "Límite S/\u00A01,800",
            "Gastaste",
            "S/\u00A00.00",
            "Aún no hay nada en enero",
        )
    }

    @Test
    fun `the last day of a month with a limit is whole`() {
        render(stateOf(pageOn(december(31), spend(december(3), 5_000L), limit = Money(180_000L))))

        assertWhole("S/\u00A01,750.00", "Para hoy, el último día del mes")
    }

    @Test
    fun `the first movement with a limit is whole`() {
        render(stateOf(pageOfNewLedger(december(27), spend(december(27), 1_200L), limit = Money(180_000L))))

        assertWhole(
            "S/\u00A01,788.00",
            "Contando desde el 27 de diciembre",
            "Tu línea empieza aquí",
            "Límite S/\u00A01,800",
        )
    }

    @Test
    fun `a closed month with the limit it had is whole`() {
        render(stateOf(closedNovember(limit = Money(180_000L))))

        assertWhole(
            "Gastaste en noviembre",
            "S/\u00A01,590.00",
            "S/\u00A0210.00 menos que tu límite de S/\u00A01,800",
            "Límite S/\u00A01,800",
            "Entró",
            "Diferencia",
        )
    }

    @Test
    fun `a limit that could not be read is whole`() {
        render(stateOf(comparedPage().withUnreadableLimit()))

        assertWhole(
            "No pudimos leer tu límite",
            "Tus movimientos sí están aquí.",
            "Reintentar",
            "Gastaste",
            "S/\u00A01,157.50",
            "Entró",
            "+S/\u00A03,200.00",
            "Jueves 24",
        )
    }

    @Test
    fun `a month with neither its last movements nor its limit read is whole`() {
        render(stateOf(comparedPage().withUnreadableLimit(), failure = ReadFailure()))

        assertWhole(
            "Puede que falte lo último",
            "No pudimos volver a leer tus movimientos ni tu límite.",
            "Reintentar",
            "Gastaste",
            "S/\u00A01,157.50",
        )
    }

    @Test
    fun `a closed month whose limit could not be read is whole`() {
        render(stateOf(closedNovember().withUnreadableLimit()))

        assertWhole(
            "Gastaste en noviembre",
            "S/\u00A01,590.00",
            "No pudimos leer tu límite",
            "Reintentar",
            "Entró",
            "Diferencia",
        )
    }

    @Test
    fun `the largest limit is whole`() {
        val page: HomePage = pageOn(
            december(27),
            income(december(3), 999_999_999L),
            spend(december(4), 1_999_999_899L),
            limit = Money(999_999_900L),
        )
        render(stateOf(page))

        assertWhole(
            "S/\u00A09,999,999.99",
            "Gastaste S/\u00A019,999,998.99 de S/\u00A09,999,999",
            "Límite S/\u00A09,999,999",
            "S/\u00A019,999,998.99",
            "+S/\u00A09,999,999.99",
        )
    }

    @Test
    fun `the offer of a limit is whole`() {
        render(stateOf(firstMovementPage().copy(isLimitOffered = true)))

        assertWhole(
            "¿Quieres saber cuánto te queda?",
            "Ponle un límite al mes. No bloquea nada ni te manda avisos.",
            "Poner un límite",
            "Ahora no",
        )
    }

    @Test
    fun `the line over the limit ends in the ink of a warning`() {
        val page: HomePage.Answered = comparedPage(limit = Money(40_000L))
        render(stateOf(page))

        val drawn: Set<Color> = colorsOverTheAxis(page.answer, firstDay = "1 dic")
        assertTrue(colors.warning in drawn, "the end of the line")
        assertTrue(colors.accentInk in drawn, "the line up to the limit")
        assertTrue(colors.textSecondary in drawn, "the limit")
    }

    @Test
    fun `the line under the limit has no warning`() {
        val page: HomePage.Answered = comparedPage(limit = Money(180_000L))
        render(stateOf(page))

        val drawn: Set<Color> = colorsOverTheAxis(page.answer, firstDay = "1 dic")
        assertTrue(colors.textSecondary in drawn, "the limit")
        assertFalse(colors.warning in drawn, "the ink of a warning")
        assertFalse(colors.borderFocus in drawn, "the line of the month before")
    }

    @Test
    fun `the line of a closed month over its limit has no warning`() {
        val page: HomePage.Answered = closedNovember(limit = Money(100_000L))
        render(stateOf(page))

        val drawn: Set<Color> = colorsOverTheAxis(page.answer, firstDay = "1 nov")
        assertTrue(colors.textPrimary in drawn, "the line of the month")
        assertFalse(colors.warning in drawn, "the ink of a warning")
    }

    @Test
    fun `amounts of seven digits are whole`() {
        val page: HomePage = pageOn(
            december(27),
            spend(november(2), 1L),
            income(december(3), 999_999_999L),
            spend(december(4), 999_999_998L),
        )
        render(HomeUiState(today = december(27), lastRead = page))

        assertWhole(
            "S/\u00A09,999,999.98",
            "S/\u00A09,999,999.97 más que hace un mes",
            "+S/\u00A09,999,999.99",
            "+S/\u00A00.01",
        )
    }

    @Test
    fun `a row with long words is whole`() {
        val rent: TransactionWithCategory = spend(december(27), 999_999_999L).copy(
            description = "Alquiler del departamento",
            accountName = "Cuenta de ahorros",
            category = foodCategory.copy(name = "Restaurantes y mercado"),
        )
        render(HomeUiState(today = december(27), lastRead = pageOn(december(27), rent)))

        assertWhole(
            "Alquiler del departamento",
            "Restaurantes y mercado\u00A0· Cuenta de ahorros",
            "S/\u00A09,999,999.99",
        )
    }

    @Test
    fun `an empty ledger is whole`() {
        render(HomeUiState(today = december(27), lastRead = HomePage.EmptyLedger(december(27))))

        assertWhole(
            "Diciembre",
            "Todavía no anotas nada",
            "Empieza con lo último que gastaste. Aquí verás cuánto llevas en el mes y en qué se va.",
            "Traer una copia",
        )
    }

    @Test
    fun `an empty month is whole`() {
        render(HomeUiState(today = december(27), lastRead = pageOn(december(27))))

        assertWhole(
            "S/\u00A00.00",
            "Aún no hay nada en diciembre",
            "Lo que anotes este mes aparecerá aquí, día por día.",
        )
    }

    @Test
    fun `a closed month is whole`() {
        render(stateOf(closedNovember()))

        assertWhole(
            "Noviembre",
            "Gastaste en noviembre",
            "S/\u00A01,590.00",
            "S/\u00A0110.00 más que en octubre",
            "1 nov",
            "Octubre",
            "30 nov",
            "Lunes 30",
        )
    }

    @Test
    fun `a closed month of another year is whole`() {
        val september = YearMonth(2025, Month.SEPTEMBER)
        val rent: TransactionWithCategory = spend(LocalDate(2025, Month.SEPTEMBER, 30), 999_999_999L)
        render(stateOf(closedPage(rent, month = september)))

        assertWhole("Septiembre 2025", "Gastaste en septiembre", "S/\u00A09,999,999.99")
    }

    @Test
    fun `an empty closed month is whole`() {
        render(stateOf(closedPage(spend(december(1), 100L))))

        assertWhole("No anotaste nada en noviembre", "Elige otro mes para ver tus gastos día por día.")
    }

    @Test
    fun `the line of a closed month is drawn in white over no ground`() {
        render(stateOf(closedNovember()))

        val drawn: Set<Color> = colorsOverTheAxis(closedNovember().answer, firstDay = "1 nov")
        assertTrue(colors.textPrimary in drawn, "the line of the month")
        assertTrue(colors.borderFocus in drawn, "the line of the month before")
        assertEquals(colors.accentInk == colors.textPrimary, colors.accentInk in drawn, "the accent")
        assertFalse(colors.accentArea in drawn, "the ground under the line")
    }

    @Test
    fun `a month that could not be read is whole`() {
        render(HomeUiState(today = december(27), failure = ReadFailure()))

        assertWhole("Diciembre", "No pudimos leer tus movimientos", "Reintentar")
    }

    @Test
    fun `a month that could not be read again is whole`() {
        render(
            HomeUiState(today = december(27), lastRead = comparedPage(), failure = ReadFailure()),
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
        render(HomeUiState(today = december(27)))

        composeRule.mainClock.advanceTimeBy(NOTICEABLE_WAIT_MS)

        assertWhole("Diciembre")
        composeRule.onNodeWithContentDescription("Cargando").assertIsDisplayed()
    }

    @Test
    fun `the lines are drawn in the inks of the theme`() {
        render(HomeUiState(today = december(27), lastRead = comparedPage()))

        val drawn: Set<Color> = colorsOverTheAxis(comparedAnswer(), firstDay = "1 dic")
        assertTrue(colors.accentInk in drawn, "the line of the month")
        assertTrue(colors.borderFocus in drawn, "the line of the month before")
        assertEquals(theme == LIGHT, colors.accentArea in drawn, "the ground under the line")
    }

    @Test
    fun `what came in is drawn in the ink of an income`() {
        render(HomeUiState(today = december(27), lastRead = comparedPage()))
        scrollTo("Sueldo")

        assertTrue(colors.success in colorsOf("Ingreso S/\u00A03,200.00"))
    }

    @Test
    fun `what was spent is not drawn in the ink of an income`() {
        render(HomeUiState(today = december(27), lastRead = comparedPage()))
        scrollTo("Comida")

        val drawn: Set<Color> = colorsOf("Gasto S/\u00A030.50")
        assertTrue(colors.textPrimary in drawn, "the ink of a spend")
        assertFalse(colors.success in drawn, "the ink of an income")
    }

    @Test
    fun `each category keeps its hue on its tile`() {
        render(HomeUiState(today = december(27), lastRead = comparedPage()))
        scrollTo("Comida")
        assertHueOn(row = "Gasto S/\u00A030.50", hue = colors.resolvedHue("orange"))

        scrollTo("Sueldo")
        assertHueOn(row = "Ingreso S/\u00A03,200.00", hue = colors.resolvedHue("green"))
    }

    private fun assertHueOn(row: String, hue: TagHue) {
        val drawn: Set<Color> = colorsOf(row)
        assertTrue(hue.ground in drawn, "the ground of $row")
        assertTrue(hue.ink in drawn, "the ink of $row")
    }

    private fun colorsOf(spokenRow: String): Set<Color> {
        val pixels: PixelMap = composeRule.onNodeWithContentDescription(spokenRow).captureToImage().toPixelMap()
        return (0 until pixels.height)
            .flatMap { y: Int -> (0 until pixels.width).map { x: Int -> pixels[x, y] } }
            .toSet()
    }

    private fun colorsOverTheAxis(answer: MonthAnswer, firstDay: String): Set<Color> {
        val line: SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(answer.spokenLine())
        val axis: SemanticsNodeInteraction = composeRule.onNodeWithText(firstDay, useUnmergedTree = true)
        val bottom: Float = axis.fetchSemanticsNode().positionInRoot.y - line.fetchSemanticsNode().positionInRoot.y
        val pixels: PixelMap = line.captureToImage().toPixelMap()
        return (0 until bottom.toInt() step 2)
            .flatMap { y: Int -> (0 until pixels.width step 2).map { x: Int -> pixels[x, y] } }
            .toSet()
    }

    private fun assertWhole(vararg expected: String) {
        expected.forEach { text: String ->
            scrollTo(text)
            composeRule.assertShownWithNoTextCut(text)
        }
    }

    private fun scrollTo(text: String) {
        val list: SemanticsNodeInteractionCollection =
            composeRule.onAllNodes(hasScrollToNodeAction(), useUnmergedTree = true)
        val isComposed: Boolean = composeRule.onAllNodesWithText(text, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .isNotEmpty()
        if (isComposed || list.fetchSemanticsNodes().isEmpty()) return

        list.onFirst().performScrollToNode(hasText(text))
    }

    private fun render(state: HomeUiState) {
        composeRule.setContent {
            EmmTheme(isDark = theme == DARK) {
                colors = LocalEmmColors.current
                HomeScreen(
                    state = state,
                    onIntent = {},
                    onOpenSearch = {},
                    onOpenSettings = {},
                    onOpenTransaction = {},
                    onOpenLimitPad = {},
                    isBringingCopy = false,
                    onBringCopy = {},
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
