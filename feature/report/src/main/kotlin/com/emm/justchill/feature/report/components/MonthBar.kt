package com.emm.justchill.feature.report.components

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.NumberFormatEs
import com.emm.justchill.core.presentation.format.monthAbbrevLabel
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.MonthTiming
import com.emm.justchill.feature.report.barFraction

private const val CENTS_PER_SOL: Double = 100.0

internal data class MonthBar(
    val month: MonthSpendUi,
    val fraction: Float,
    val limitFraction: Float?,
    val tone: BarTone,
) {

    val isShownMonth: Boolean
        get() = tone != BarTone.OtherMonth

    val label: String
        get() = "${month.month.monthAbbrevLabel()}\n${NumberFormatEs.integerRounded(month.spend.cents / CENTS_PER_SOL)}"
}

internal fun monthBars(months: List<MonthSpendUi>, timing: MonthTiming): List<MonthBar> {
    val largest: Money = months.flatMap { month: MonthSpendUi -> listOfNotNull(month.spend, month.limit) }
        .maxBy(Money::cents)
    return months.map { month: MonthSpendUi ->
        MonthBar(
            month = month,
            fraction = barFraction(month.spend, largest),
            limitFraction = month.limit?.let { limit: Money -> barFraction(limit, largest) },
            tone = if (month == months.last()) timing.barTone else BarTone.OtherMonth,
        )
    }
}
