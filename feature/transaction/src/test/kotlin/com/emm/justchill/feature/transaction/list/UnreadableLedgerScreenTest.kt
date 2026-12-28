package com.emm.justchill.feature.transaction.list

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private val UNREAD_SEARCH: RowsSubject = RowsSubject.of(FIXTURE_MONTH, TransactionFilter(query = "pan"))

@RunWith(RobolectricTestRunner::class)
class UnreadableLedgerScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a month that could not be read says so in the list`() {
        render(unreadMonth(LedgerView.List))

        composeRule.onNodeWithText(MONTH_SENTENCE).assertIsDisplayed()
    }

    @Test
    fun `a month that could not be read says so in the categories`() {
        render(unreadMonth(LedgerView.Categories))

        composeRule.onNodeWithText(MONTH_SENTENCE).assertIsDisplayed()
    }

    @Test
    fun `a month that could not be read says so in the days`() {
        render(unreadMonth(LedgerView.Days))

        composeRule.onNodeWithText(MONTH_SENTENCE).assertIsDisplayed()
    }

    @Test
    fun `a month that could not be read draws no total`() {
        render(unreadMonth(LedgerView.List).copy(summary = MonthSummaryUi(income = Money.Zero, spend = Money.Zero)))

        composeRule.onNodeWithText(MONTH_SENTENCE).assertIsDisplayed()
        composeRule.onNodeWithText("Gastado").assertDoesNotExist()
    }

    @Test
    fun `a search that could not be read says so`() {
        val unreadSearch: SeeTransactionsUiState = unreadMonth(LedgerView.List)
            .copy(query = "pan", askedSubject = UNREAD_SEARCH, failedSubject = UNREAD_SEARCH)
        render(unreadSearch)

        composeRule.onNodeWithText(
            "No pudimos leer tus movimientos: cambia de pestaña y vuelve para intentarlo de nuevo.",
        ).assertIsDisplayed()
    }

    @Test
    fun `a month still being read claims nothing`() {
        render(unreadMonth(LedgerView.List).copy(failedSubject = null))

        composeRule.onNode(hasText("Mayo") and isHeading()).assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Sin movimientos este mes").assertDoesNotExist()
    }

    @Test
    fun `a month that kept its rows never says it could not be read`() {
        val kept: SeeTransactionsUiState = monthOf(movements = 1)
        render(kept.copy(failedSubject = kept.askedSubject))

        composeRule.onNodeWithText("Pan 1").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }

    @Test
    fun `categories that could not be read say so in the filter`() {
        render(monthOf(movements = 1).copy(showFilterSheet = true, hasCategoryReadFailed = true))

        composeRule.onNodeWithText(
            "No pudimos leer tus categorías: cambia de pestaña y vuelve para intentarlo de nuevo.",
        ).assertIsDisplayed()
    }

    @Test
    fun `categories that could not be read are not counted as zero`() {
        render(monthOf(movements = 1).copy(showFilterSheet = true, hasCategoryReadFailed = true))

        composeRule.onNodeWithText("Filtrar movimientos").assertIsDisplayed()
        composeRule.onNodeWithText("· 0", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Buscar entre 0 categorías").assertDoesNotExist()
    }

    @Test
    fun `categories that were read are counted in the filter`() {
        render(monthOf(movements = 1).copy(showFilterSheet = true, hasReadCategories = true, spendCount = 3))

        composeRule.onNodeWithText("Gastos · 3").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }

    private fun unreadMonth(view: LedgerView): SeeTransactionsUiState = SeeTransactionsUiState(
        month = FIXTURE_MONTH,
        view = view,
        failedSubject = RowsSubject.of(FIXTURE_MONTH, TransactionFilter.None),
        movementCount = 12L,
    )

    private fun render(state: SeeTransactionsUiState) {
        composeRule.setContent {
            EmmTheme { SeeTransactionsContent(state = state, onIntent = {}, navigateToEdit = {}) }
        }
    }

    private companion object {
        const val MONTH_SENTENCE: String =
            "No pudimos leer este mes: cambia de mes o de pestaña y vuelve para intentarlo de nuevo."
    }
}
