package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth

data class MonthReportUi(
    val month: YearMonth,
    val timing: MonthTiming,
    val spend: Money,
    val income: Money,
    val differenceWithMonthBefore: Money?,
    val categories: List<CategorySpendUi>,
    val accounts: List<AccountSpendUi>,
    val lastMonths: List<MonthSpendUi>,
    val hasMovements: Boolean,
) {

    val hasIncome: Boolean
        get() = income.cents > 0L

    val comparedMonths: List<MonthSpendUi>
        get() {
            val hasSpend: Boolean = lastMonths.any { lastMonth: MonthSpendUi -> lastMonth.spend.cents > 0L }
            return if (lastMonths.size > 1 && hasSpend) lastMonths else emptyList()
        }
}
