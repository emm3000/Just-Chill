package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionFilter
import kotlinx.datetime.number

@Composable
internal fun rememberTransactionsListState(state: SeeTransactionsUiState): LazyListState {
    val month: YearMonth? = state.rowsSubject?.month
    val filter: TransactionFilter? = state.rowsSubject?.filter

    return key(
        state.isMonthPage,
        month?.year,
        month?.month?.number,
        filter?.query,
        filter?.categoryIds?.firstOrNull()?.value,
        filter?.minAmount?.cents,
        filter?.maxAmount?.cents,
    ) {
        val places: Map<LedgerView, LazyListState> = LedgerView.entries.associateWith { view: LedgerView ->
            key(view) { rememberLazyListState() }
        }
        val listState: LazyListState = places.getValue(state.placeHolder)
        StayAtTheTopWhenRowsArrive(listState, state.days)
        listState
    }
}

private val SeeTransactionsUiState.placeHolder: LedgerView
    get() = if (isMonthPage) LedgerView.List else shownView

@Composable
private fun StayAtTheTopWhenRowsArrive(listState: LazyListState, days: List<DayGroup>) {
    DisposableEffect(listState, days) {
        val isAtTheTop: Boolean = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        if (isAtTheTop) listState.requestScrollToItem(0)
        onDispose {}
    }
}
