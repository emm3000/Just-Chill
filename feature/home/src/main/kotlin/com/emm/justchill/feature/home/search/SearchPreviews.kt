package com.emm.justchill.feature.home.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.DayTransactionUi
import kotlinx.datetime.Month

private val previewTotals: FoundTotals = FoundTotals(count = 1, spend = Money(1_250L), income = null)

private val previewFilter: TransactionFilter =
    TransactionFilter(query = "taxi", categoryIds = setOf(CategoryId("car")))

private val previewState: SearchUiState = SearchUiState(
    filter = previewFilter,
    categories = SearchCategories.Read(
        listOf(SelectableCategory(CategoryId("car"), "Transporte", "car", CategoryType.Spend, "blue")),
    ),
    lastResults = SearchResults(
        asked = previewFilter,
        totals = previewTotals,
        months = listOf(
            FoundMonthUi(
                month = YearMonth(2026, Month.DECEMBER),
                title = "Diciembre, 1 movimiento",
                totals = previewTotals,
                transactions = listOf(
                    DayTransactionUi(
                        transactionId = TransactionId("taxi"),
                        type = TransactionType.Spend,
                        amount = Money(1_250L),
                        title = "Taxi a casa",
                        detail = "Hoy · Efectivo",
                        icon = CategoryIcon.Car,
                        colorId = "blue",
                    ),
                ),
            ),
        ),
        isSomethingLeftOut = false,
    ),
)

@Preview
@Composable
private fun SearchFoundDarkPreview() {
    SearchPreview(isDark = true, state = previewState)
}

@Preview
@Composable
private fun SearchFoundLightPreview() {
    SearchPreview(isDark = false, state = previewState)
}

@Preview
@Composable
private fun SearchNothingAskedPreview() {
    SearchPreview(isDark = true, state = SearchUiState())
}

@Preview
@Composable
private fun SearchCategoriesSheetPreview() {
    SearchPreview(isDark = true, state = previewState.copy(openSheet = SearchSheet.Categories))
}

@Preview
@Composable
private fun SearchAmountsSheetPreview() {
    SearchPreview(isDark = true, state = previewState.copy(openSheet = SearchSheet.Amounts(TypedAmountRange())))
}

@Composable
private fun SearchPreview(isDark: Boolean, state: SearchUiState) {
    EmmTheme(isDark = isDark) {
        SearchScreen(state = state, onIntent = {}, onBack = {}, onOpenTransaction = {})
    }
}
