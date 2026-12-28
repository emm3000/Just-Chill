package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import kotlinx.datetime.LocalDate

internal fun buildMonthAnswer(today: LocalDate, ledger: MonthLedger.Noted): MonthAnswer {
    val month = MonthByDay(YearMonth.of(today), ledger.monthAndMonthBefore)
    val monthBefore = MonthByDay(month.month.previous(), ledger.monthAndMonthBefore)

    return MonthAnswer(
        today = today,
        spend = month.spend,
        income = month.income,
        net = month.net,
        runningSpend = month.runningSpendUntil(today),
        reference = when {
            ledger.firstDay <= today.sameDayIn(monthBefore.month) -> monthBefore.asReferenceOf(month, today)
            ledger.firstDay == today && ledger.lastDay == today -> LineReference.FirstDayOfLedger
            else -> LineReference.NothingToCompare
        },
    )
}

private fun LocalDate.sameDayIn(month: YearMonth): LocalDate =
    month.dates().let { dates: List<LocalDate> -> dates.getOrElse(day - 1) { dates.last() } }

private fun MonthByDay.asReferenceOf(month: MonthByDay, today: LocalDate): LineReference.MonthBefore =
    LineReference.MonthBefore(
        month = this.month,
        runningSpend = runningSpend.take(month.runningSpend.size),
        difference = month.spendDifferenceUntil(today, this),
    )
