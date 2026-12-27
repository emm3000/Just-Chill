package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key

@Composable
internal fun rememberTransactionsListState(state: SeeTransactionsUiState): LazyListState = key(
    state.month,
    state.query,
    state.activeCategory?.id,
    state.minAmount,
    state.maxAmount,
    state.isSearchOpen,
) {
    rememberLazyListState()
}
