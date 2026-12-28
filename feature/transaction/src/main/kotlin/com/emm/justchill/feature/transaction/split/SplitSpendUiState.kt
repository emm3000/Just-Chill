package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.presentation.mvi.UiState

data class SplitSpendUiState(val page: SplitSpendPage = SplitSpendPage.Loading) : UiState {

    val splitting: SplitSpendPage.Splitting? get() = page as? SplitSpendPage.Splitting

    fun withSplitting(change: SplitSpendPage.Splitting.() -> SplitSpendPage.Splitting): SplitSpendUiState =
        splitting?.let { shown: SplitSpendPage.Splitting -> copy(page = shown.change()) } ?: this
}
