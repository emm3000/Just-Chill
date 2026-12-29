package com.emm.justchill.feature.report

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpRect
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SHARE: String = "Compartir el resumen"
private const val FAILED: String = "No pudimos leer este mes"
private const val EMPTY_LEDGER: String = "Aún no hay qué resumir"
private const val RETRY: String = "Reintentar"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class ReportScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<ReportIntent> = mutableListOf()
    private val openedCategories: MutableList<Pair<YearMonth, String>> = mutableListOf()
    private var state: ReportUiState by mutableStateOf(ReportUiState(month = december, currentMonth = december))
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of the current month is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(ReportPage.Loaded(decemberReport), expected = "S/\u00A01,157.50")
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of a closed month is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(ReportPage.Loaded(novemberReport), expected = checkNotNull(novemberReport.closingText))
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of a month with nothing noted is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(ReportPage.Loaded(emptyDecemberReport), expected = emptyDecemberReport.emptyMonthTitle)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of an empty ledger is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(ReportPage.EmptyLedger, expected = EMPTY_LEDGER)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of a failure is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(ReportPage.Failed(), expected = FAILED)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of an outdated month is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(
            ReportPage.Loaded(decemberReport, freshness = ReportFreshness.Outdated),
            expected = "No pudimos volver a leer este mes.",
        )
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the largest amounts are whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(ReportPage.Loaded(fortuneReport()), expected = "S/\u00A09,999,999.99")
    }

    @Test
    fun `months whose figures fit stand side by side`() {
        render(ReportPage.Loaded(decemberReport))

        assertEquals(monthBounds("Julio").top, monthBounds("Diciembre").top)
    }

    @Test
    fun `months whose figures do not fit go one under the other`() {
        render(ReportPage.Loaded(fortuneReport()))

        assertEquals(monthBounds("Julio").left, monthBounds("Diciembre").left)
        assertTrue(monthBounds("Julio").bottom <= monthBounds("Agosto").top)
    }

    @Test
    fun `a bar of a month is read with its exact amount`() {
        render(ReportPage.Loaded(decemberReport))

        composeRule.onNodeWithContentDescription("Diciembre: gastaste S/\u00A01,157.50").assertExists()
    }

    @Test
    fun `what came in is read in one stop`() {
        render(ReportPage.Loaded(decemberReport))

        composeRule.onNode(hasText("Entró") and hasText("+S/\u00A03,200.00")).assertExists()
    }

    @Test
    fun `a category is read in one stop`() {
        render(ReportPage.Loaded(decemberReport))

        composeRule.onNode(hasText("Comida") and hasText("65\u00A0%") and hasText("S/\u00A0752.50")).assertExists()
    }

    @Test
    fun `an account is read in one stop`() {
        render(ReportPage.Loaded(decemberReport))

        composeRule.onNode(hasText("Yape") and hasText("17 movimientos") and hasText("S/\u00A0757.50")).assertExists()
    }

    @Test
    fun `only the header beside the categories can be pressed`() {
        render(ReportPage.Loaded(decemberReport))

        val pressable: SemanticsMatcher = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)
        assertEquals(
            2 + decemberReport.categories.size,
            composeRule.onAllNodes(pressable).fetchSemanticsNodes().size,
        )
    }

    @Test
    fun `a category opens in the month on screen`() {
        render(ReportPage.Loaded(novemberReport))

        composeRule.onNode(hasText("Comida")).performScrollTo().performClick()

        assertEquals(listOf(november to "Comida"), openedCategories)
    }

    @Test
    fun `a bar of a month is read with the limit it had`() {
        render(ReportPage.Loaded(limitedReport))

        composeRule
            .onNodeWithContentDescription("Diciembre: gastaste S/\u00A01,157.50, límite S/\u00A01,800")
            .assertExists()
        composeRule.onNodeWithContentDescription("Julio: gastaste S/\u00A01,640.00").assertExists()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of a month with a limit is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(ReportPage.Loaded(limitedReport), expected = "Límite de diciembre S/\u00A01,800")
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of a closed month whose limit changed is whole on the smallest phone at font scale 1_3`() {
        assertEveryWordIsWhole(
            ReportPage.Loaded(closedReportWithAChangedLimit),
            expected = "Límite de noviembre S/\u00A01,800",
        )
    }

    @Test
    fun `an empty month leaves out what came in`() {
        render(ReportPage.Loaded(decemberReport))
        composeRule.onNode(hasText("Entró")).assertExists()

        show(ReportPage.Loaded(emptyDecemberReport))

        composeRule.onNode(hasText("Entró")).assertDoesNotExist()
        composeRule.onNodeWithText("Aún no hay nada en diciembre").assertIsDisplayed()
    }

    @Test
    fun `a month with nothing in leaves out what came in beside what went out`() {
        render(ReportPage.Loaded(decemberReport.copy(income = Money(1L))))
        composeRule.onNode(hasText("Entró")).assertExists()
        composeRule.onNode(hasText("Salió")).assertExists()

        show(ReportPage.Loaded(decemberReport.copy(income = Money.Zero)))

        composeRule.onNode(hasText("Entró")).assertDoesNotExist()
        composeRule.onNode(hasText("Salió")).assertDoesNotExist()
        composeRule.onNode(hasText("Comida")).assertExists()
    }

    @Test
    fun `a month with money in alone keeps what went out at zero`() {
        val onlyIncome: MonthReportUi =
            decemberReport.copy(spend = Money.Zero, categories = emptyList(), accounts = emptyList())

        render(ReportPage.Loaded(onlyIncome))

        composeRule.onNode(hasText("Salió") and hasText("S/\u00A00.00")).assertExists()
    }

    @Test
    fun `the last account scrolls into view`() {
        render(ReportPage.Loaded(decemberReport))

        composeRule.onNode(hasText("Efectivo")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a month chosen from a scrolled page opens at the top`() {
        render(ReportPage.Loaded(decemberReport))
        composeRule.onNode(hasText("Efectivo")).performScrollTo()
        composeRule.onNodeWithText("Gastaste").assertIsNotDisplayed()

        state = state.copy(month = november, page = ReportPage.Loaded(novemberReport))

        composeRule.onNodeWithText("Gastaste en noviembre").assertIsDisplayed()
    }

    @Test
    fun `a failure offers no figure to share`() {
        render(ReportPage.Loaded(decemberReport))
        composeRule.onNodeWithContentDescription(SHARE).assertExists()

        show(ReportPage.Failed())

        composeRule.onNodeWithContentDescription(SHARE).assertDoesNotExist()
        composeRule.onNode(hasText("S/", substring = true)).assertDoesNotExist()
    }

    @Test
    fun `an empty ledger has nothing to share`() {
        render(ReportPage.Loaded(decemberReport))
        composeRule.onNodeWithContentDescription(SHARE).assertExists()

        show(ReportPage.EmptyLedger)

        composeRule.onNodeWithContentDescription(SHARE).assertDoesNotExist()
    }

    @Test
    fun `the button of a failure asks to read again`() {
        render(ReportPage.Failed())

        composeRule.onNodeWithText(RETRY).performClick()

        assertEquals(listOf<ReportIntent>(ReportIntent.RetryClicked), intents)
    }

    @Test
    fun `an outdated month keeps its figures beside the way to read again`() {
        render(ReportPage.Loaded(decemberReport, freshness = ReportFreshness.Outdated))

        composeRule.onNode(hasText("Gastaste") and hasText("S/\u00A01,157.50")).assertExists()
        composeRule.onNodeWithText(RETRY).performClick()

        assertEquals(listOf<ReportIntent>(ReportIntent.RetryClicked), intents)
    }

    @Test
    fun `a failure being retried asks once`() {
        render(ReportPage.Failed())

        assertRetryAsksOnce(retrying = ReportPage.Failed(isRetrying = true))
    }

    @Test
    fun `an outdated month being retried asks once`() {
        render(ReportPage.Loaded(decemberReport, freshness = ReportFreshness.Outdated))

        assertRetryAsksOnce(ReportPage.Loaded(decemberReport, ReportFreshness.RetryingOutdated))
    }

    @Test
    fun `the title opens the months`() {
        render(ReportPage.Loaded(decemberReport))

        composeRule.onNode(hasText("Diciembre") and hasClickAction()).performClick()

        assertEquals(listOf<ReportIntent>(ReportIntent.MonthTitleClicked), intents)
    }

    @Test
    fun `the sheet names the month shown and marks its chip`() {
        openTheMonths()

        composeRule.onNode(isHeading() and hasText("Diciembre 2026") and hasAnyAncestor(isDialog())).assertIsDisplayed()
        monthChip("Diciembre 2026").assertIsSelected()
        monthChip("Noviembre 2026").assertIsNotSelected()
    }

    @Test
    fun `a month of the sheet is chosen and closes it`() {
        openTheMonths()

        monthChip("Noviembre 2026").performClick()

        assertEquals(listOf(ReportIntent.MonthSelected(november), ReportIntent.MonthSheetDismissed), intents)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every word of the sheet is whole on the smallest phone at font scale 1_3`() {
        state = state.copy(isMonthSheetOpen = true, firstMonth = november)

        assertEveryWordIsWhole(ReportPage.Loaded(decemberReport), expected = "Diciembre 2026")
    }

    @Test
    fun `the header button shares the month`() {
        render(ReportPage.Loaded(decemberReport))

        composeRule.onNodeWithContentDescription(SHARE).performClick()

        assertEquals(listOf<ReportIntent>(ReportIntent.ShareClicked), intents)
    }

    private fun openTheMonths() {
        state = state.copy(isMonthSheetOpen = true, firstMonth = november)
        render(ReportPage.Loaded(decemberReport))
    }

    private fun monthChip(spoken: String): SemanticsNodeInteraction =
        composeRule.onNode(hasContentDescription(spoken) and hasClickAction() and hasAnyAncestor(isDialog()))

    private fun assertRetryAsksOnce(retrying: ReportPage) {
        val retryCenter: Offset = composeRule.onNodeWithText(RETRY).fetchSemanticsNode().boundsInRoot.center
        composeRule.onNodeWithText(RETRY).performClick()
        show(retrying)

        composeRule.onRoot().performTouchInput { click(retryCenter) }

        assertEquals(listOf<ReportIntent>(ReportIntent.RetryClicked), intents)
    }

    private fun assertEveryWordIsWhole(page: ReportPage, expected: String) {
        render(page)
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            val texts: List<TextLayoutResult> = composeRule.everyDrawnText()
            assertTrue(texts.any { text: TextLayoutResult -> text.words == expected }, "$expected is not drawn")
            assertEquals(emptyList(), texts.filter { it.isCut() || it.isWordBroken() }.map { it.words })
        }
    }

    private fun fortuneReport(): MonthReportUi {
        val fortune = Money(999_999_999L)
        val underOnePercentOfIt = Money(9_999_999L)
        return novemberReport.copy(
            month = december,
            spend = fortune,
            income = fortune,
            differenceWithMonthBefore = fortune,
            categories = decemberReport.categories.map { category: CategorySpendUi ->
                category.copy(spend = if (category.wholePercent == 0) underOnePercentOfIt else fortune)
            },
            accounts = decemberReport.accounts.map { it.copy(spend = fortune) },
            lastMonths = decemberReport.lastMonths.map { it.copy(spend = fortune) },
        )
    }

    private fun monthBounds(name: String): DpRect =
        composeRule.onNodeWithContentDescription("$name: gastaste", substring = true).getUnclippedBoundsInRoot()

    private fun show(page: ReportPage) {
        state = state.copy(page = page)
        composeRule.waitForIdle()
    }

    private fun render(page: ReportPage) {
        val month: YearMonth = (page as? ReportPage.Loaded)?.report?.month ?: december
        state = state.copy(month = month, page = page)
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                ReportContent(
                    state = state,
                    onIntent = { intent: ReportIntent -> intents += intent },
                    onOpenCategory = { month: YearMonth, category: CategorySpendUi ->
                        openedCategories += month to category.name
                    },
                )
            }
        }
        composeRule.waitForIdle()
    }
}
