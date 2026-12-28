package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import kotlinx.datetime.LocalDate

internal fun buildMonthAnswer(today: LocalDate, month: YearMonth, ledger: MonthLedger.Noted): MonthAnswer {
    val byDay = MonthByDay(month, ledger.monthAndMonthBefore)
    val monthBefore = MonthByDay(month.previous(), ledger.monthAndMonthBefore)
    val isClosed: Boolean = month < YearMonth.of(today)

    return MonthAnswer(
        today = today,
        month = month,
        spend = byDay.spend,
        income = byDay.income,
        net = byDay.net,
        runningSpend = byDay.runningSpendUntil(today),
        reference = if (isClosed) {
            closedReference(byDay, monthBefore, ledger)
        } else {
            currentReference(today, byDay, monthBefore, ledger)
        },
    )
}

private fun closedReference(month: MonthByDay, monthBefore: MonthByDay, ledger: MonthLedger.Noted): LineReference {
    if (YearMonth.of(ledger.firstDay) > monthBefore.month) return LineReference.NothingToCompare

    val days: Int = month.runningSpend.size
    val isLonger: Boolean = monthBefore.runningSpend.size > days
    return LineReference.MonthBefore(
        month = monthBefore.month,
        runningSpend = if (isLonger) {
            monthBefore.runningSpend.take(days - 1) + monthBefore.spend
        } else {
            monthBefore.runningSpend
        },
        difference = month.spend - monthBefore.spend,
    )
}

private fun currentReference(
    today: LocalDate,
    month: MonthByDay,
    monthBefore: MonthByDay,
    ledger: MonthLedger.Noted,
): LineReference = when {
    ledger.firstDay <= today.sameDayIn(monthBefore.month) ->
        LineReference.MonthBefore(
            month = monthBefore.month,
            runningSpend = monthBefore.runningSpend.take(month.runningSpend.size),
            difference = month.spendDifferenceUntil(today, monthBefore),
        )

    ledger.firstDay == today && ledger.lastDay == today -> LineReference.FirstDayOfLedger

    else -> LineReference.NothingToCompare
}

private fun LocalDate.sameDayIn(month: YearMonth): LocalDate =
    month.dates().let { dates: List<LocalDate> -> dates.getOrElse(day - 1) { dates.last() } }
