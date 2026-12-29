package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.LocalDate

data class MonthAnswer(
    val today: LocalDate,
    val month: YearMonth,
    val spend: Money,
    val income: Money,
    val net: Money,
    val runningSpend: List<Money>,
    val reference: LineReference,
) {
    val isClosed: Boolean = month < YearMonth.of(today)

    val spendUntilToday: Money = runningSpend.last()

    val isFirstDayOfLedger: Boolean
        get() = when (reference) {
            is LineReference.Limit -> reference.isFirstDayOfLedger
            is LineReference.UnreadableLimit -> reference.isFirstDayOfLedger
            LineReference.FirstDayOfLedger -> true
            is LineReference.MonthBefore, LineReference.NothingToCompare -> false
        }

    val unreadableLimit: LineReference.UnreadableLimit?
        get() = reference as? LineReference.UnreadableLimit

    val isSpendTheFigure: Boolean
        get() = isClosed || (limit == null && unreadableLimit == null)

    val limit: LineReference.Limit?
        get() = reference as? LineReference.Limit

    val limitStillRunning: LineReference.Limit?
        get() = limit.takeUnless { isClosed }
}
