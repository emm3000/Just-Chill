package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.transaction.TransactionFilter

data class SearchResults(
    val asked: TransactionFilter,
    val totals: FoundTotals,
    val months: List<FoundMonthUi>,
    val isSomethingLeftOut: Boolean,
)
