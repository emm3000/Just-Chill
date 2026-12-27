package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.lazy.LazyListScope

internal fun LazyListScope.shownViewItems(
    state: SeeTransactionsUiState,
    onIntent: (SeeTransactionsIntent) -> Unit,
    navigateToEdit: (String) -> Unit,
) {
    val openGroup: (LedgerGroupKey) -> Unit = { key: LedgerGroupKey ->
        onIntent(SeeTransactionsIntent.LedgerViewIntent.OnGroupOpened(key))
    }

    when (state.shownView) {
        LedgerView.List -> dayGroupItems(
            days = state.days,
            isCrossMonth = state.isFilterActive,
            onItemClick = navigateToEdit,
        )

        LedgerView.Categories -> {
            newestResultsItem(state)
            categoryGroupItems(categories = state.categories.orEmpty(), onOpen = openGroup)
        }

        LedgerView.Days -> {
            newestResultsItem(state)
            calendarItems(
                months = state.calendar.orEmpty(),
                isMonthNamed = !state.isMonthPage,
                onOpen = openGroup,
            )
        }
    }
}

private fun LazyListScope.newestResultsItem(state: SeeTransactionsUiState) {
    if (!state.isCappedAtNewestResults) return
    item(key = "newest-results", contentType = "newest-results") { NewestResultsLine() }
}
