package com.emm.justchill.feature.report.categoryreport

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.ReportFreshness
import com.emm.justchill.feature.report.everyDrawnText
import com.emm.justchill.feature.report.isCut
import com.emm.justchill.feature.report.isWordBroken
import com.emm.justchill.feature.report.words
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val RETRY: String = "Reintentar"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class CategoryReportScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<CategoryReportIntent> = mutableListOf()
    private val openedMovements: MutableList<String> = mutableListOf()
    private var backs: Int = 0
    private var state: CategoryReportUiState by mutableStateOf(CategoryReportUiState(openedAs = "Comida"))
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    @Config(qualifiers = "w360dp-h1600dp-xhdpi", fontScale = 1.3f)
    fun `every word of the current month is whole at the narrowest width at font scale 1_3`() {
        assertEveryWordIsWhole(CategoryReportPage.Loaded(decemberFood), expected = "Martes 22 · Efectivo")
    }

    @Test
    @Config(qualifiers = "w360dp-h1600dp-xhdpi", fontScale = 1.3f)
    fun `every word of a closed month is whole at the narrowest width at font scale 1_3`() {
        assertEveryWordIsWhole(CategoryReportPage.Loaded(novemberFood), expected = "Los cinco meses hasta noviembre")
    }

    @Test
    @Config(qualifiers = "w360dp-h1600dp-xhdpi", fontScale = 1.3f)
    fun `every word of a month with nothing in the category is whole at font scale 1_3`() {
        assertEveryWordIsWhole(
            CategoryReportPage.Loaded(foodWithNothingInDecember),
            expected = "Aún no hay gastos aquí en diciembre.",
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h1600dp-xhdpi", fontScale = 1.3f)
    fun `the largest amounts are whole at the narrowest width at font scale 1_3`() {
        val fortune = Money(999_999_999L)
        val report: CategoryReportUi = decemberFood.copy(
            spend = fortune,
            differenceWithMonthBefore = fortune,
            lastMonths = decemberFood.lastMonths.map { month: MonthSpendUi -> month.copy(spend = fortune) },
            movements = decemberFood.movements.map { it.copy(amount = fortune) },
        )

        assertEveryWordIsWhole(CategoryReportPage.Loaded(report), expected = "S/\u00A09,999,999.99")
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of a failure is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(CategoryReportPage.Failed(), expected = "No pudimos leer esta categoría")
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of a deleted category is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(CategoryReportPage.DeletedCategory, expected = "Esta categoría ya no existe")
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of an outdated page is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(
            CategoryReportPage.Loaded(decemberFood, ReportFreshness.Outdated),
            expected = "No pudimos volver a leer esta categoría.",
        )
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the last movement scrolls into view on the smallest phone at font scale 1_3`() {
        render(CategoryReportPage.Loaded(decemberFood))

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Martes 22 · Efectivo"))

        composeRule.onNode(hasText("Martes 22 · Efectivo")).assertIsDisplayed()
    }

    @Test
    fun `a bar of a month is read with its exact amount`() {
        render(CategoryReportPage.Loaded(decemberFood))

        composeRule.onNodeWithContentDescription("Diciembre: gastaste S/\u00A0375.60").assertExists()
    }

    @Test
    fun `a movement is read in one stop`() {
        render(CategoryReportPage.Loaded(decemberFood))

        composeRule
            .onNode(hasText("Almuerzo") and hasText("Hoy · Yape") and hasText("S/\u00A018.00"))
            .assertExists()
    }

    @Test
    fun `a movement opens`() {
        render(CategoryReportPage.Loaded(decemberFood))

        composeRule.onNode(hasText("Almuerzo")).performClick()

        assertEquals(listOf("lunch"), openedMovements)
    }

    @Test
    fun `a month with nothing in the category says so in place of its rows`() {
        render(CategoryReportPage.Loaded(decemberFood))
        composeRule.onNodeWithText("2 movimientos").assertExists()

        show(CategoryReportPage.Loaded(foodWithNothingInDecember))

        composeRule.onNodeWithText("2 movimientos").assertDoesNotExist()
        composeRule.onNodeWithText("Aún no hay gastos aquí en diciembre.").assertExists()
    }

    @Test
    fun `the button of a failure asks to read again`() {
        render(CategoryReportPage.Failed())

        composeRule.onNodeWithText(RETRY).performClick()

        assertEquals(listOf<CategoryReportIntent>(CategoryReportIntent.RetryClicked), intents)
    }

    @Test
    fun `an outdated page keeps its figures beside the way to read again`() {
        render(CategoryReportPage.Loaded(decemberFood, ReportFreshness.Outdated))

        composeRule.onNode(hasText("S/\u00A0375.60")).assertExists()
        composeRule.onNodeWithText(RETRY).performClick()

        assertEquals(listOf<CategoryReportIntent>(CategoryReportIntent.RetryClicked), intents)
    }

    @Test
    fun `the arrow goes back`() {
        render(CategoryReportPage.Loaded(decemberFood))

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, backs)
    }

    private fun assertEveryWordIsWhole(page: CategoryReportPage, expected: String) {
        render(page)
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            val texts: List<TextLayoutResult> = composeRule.everyDrawnText()
            assertTrue(texts.any { text: TextLayoutResult -> text.words == expected }, "$expected is not drawn")
            assertEquals(emptyList(), texts.filter { it.isCut() || it.isWordBroken() }.map { it.words })
        }
    }

    private fun show(page: CategoryReportPage) {
        state = state.copy(page = page)
        composeRule.waitForIdle()
    }

    private fun render(page: CategoryReportPage) {
        state = state.copy(page = page)
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                CategoryReportScreen(
                    state = state,
                    onIntent = { intent: CategoryReportIntent -> intents += intent },
                    onOpenMovement = { transactionId: String -> openedMovements += transactionId },
                    onBack = { backs += 1 },
                )
            }
        }
        composeRule.waitForIdle()
    }
}
