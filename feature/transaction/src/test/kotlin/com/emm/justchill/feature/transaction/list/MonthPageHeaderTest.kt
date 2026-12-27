package com.emm.justchill.feature.transaction.list

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class MonthPageHeaderTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<SeeTransactionsIntent> = mutableListOf()

    @Test
    fun `each total is read with its own name`() {
        render(monthOf(movements = 1))

        property("Gastado", "${CURRENCY_PREFIX}25.00").assertIsDisplayed()
        property("Entró", "${CURRENCY_PREFIX}100.00").assertIsDisplayed()
    }

    @Test
    fun `a positive net carries a plus`() {
        render(monthOf(movements = 1))

        property("Neto", "+${CURRENCY_PREFIX}75.00").assertIsDisplayed()
    }

    @Test
    fun `a net below zero keeps its sign`() {
        render(monthOf(movements = 1).copy(summary = MonthSummaryUi(income = Money.Zero, spend = Money(2_500L))))

        property("Neto", "−${CURRENCY_PREFIX}25.00").assertIsDisplayed()
    }

    @Test
    fun `the month opens its picker`() {
        render(monthOf(movements = 1))

        title("Mayo").performClick()

        assertEquals(
            listOf<SeeTransactionsIntent>(SeeTransactionsIntent.ScreenChromeIntent.OnMonthPickerRequested),
            intents,
        )
    }

    @Test
    fun `a month of another year says its year`() {
        val currentMonth = YearMonth(FIXTURE_MONTH.year + 1, FIXTURE_MONTH.month)
        render(monthOf(movements = 1).copy(currentMonth = currentMonth))

        title("Mayo 2026").assertIsDisplayed()
    }

    @Test
    fun `a month with no movements still opens the picker`() {
        render(monthWithNoRows())

        title("Mayo").assertHasClickAction()
    }

    @Test
    fun `a month with no movements leaves its totals out`() {
        render(monthWithNoRows())

        composeRule.onNodeWithText("Sin movimientos este mes").assertIsDisplayed()
        composeRule.onNodeWithText("Gastado").assertDoesNotExist()
    }

    @Test
    fun `the first launch offers no other month`() {
        render(firstLaunch())

        title("Mayo").assertHasNoClickAction()
    }

    @Test
    fun `the first launch says there is nothing yet`() {
        render(firstLaunch())

        composeRule.onNodeWithText("Aún sin transacciones").assertIsDisplayed()
    }

    private fun monthWithNoRows(): SeeTransactionsUiState = monthOf(movements = 1).copy(days = emptyList())

    private fun firstLaunch(): SeeTransactionsUiState =
        SeeTransactionsUiState(month = FIXTURE_MONTH, movementCount = 0L)

    private fun title(text: String): SemanticsNodeInteraction = composeRule.onNode(hasText(text) and isHeading())

    private fun property(label: String, value: String): SemanticsNodeInteraction {
        val isWholeRow: SemanticsMatcher = hasText(label) and hasText(value)
        return composeRule.onNode(isWholeRow)
    }

    private fun render(state: SeeTransactionsUiState) {
        composeRule.setContent {
            EmmTheme { SeeTransactionsContent(state = state, onIntent = intents::add, navigateToEdit = {}) }
        }
    }
}
