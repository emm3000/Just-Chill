package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.feature.home.DayTransactionUi

data class FoundMonthUi(
    val month: YearMonth,
    val title: String,
    val totals: FoundTotals,
    val transactions: List<DayTransactionUi>,
)
