package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth

data class MonthSpendUi(val month: YearMonth, val spend: Money, val limit: Money? = null)

internal fun List<MonthSpendUi>.whenComparable(): List<MonthSpendUi> {
    val hasSpend: Boolean = any { month: MonthSpendUi -> month.spend.cents > 0L }
    return if (size > 1 && hasSpend) this else emptyList()
}

internal fun List<MonthSpendUi>.wholeDifferenceWithMonthBefore(month: YearMonth): Money? =
    spendOf(month.previous())?.let { spendBefore: Money -> spendOf(month)?.minus(spendBefore) }

private fun List<MonthSpendUi>.spendOf(month: YearMonth): Money? =
    firstOrNull { lastMonth: MonthSpendUi -> lastMonth.month == month }?.spend
