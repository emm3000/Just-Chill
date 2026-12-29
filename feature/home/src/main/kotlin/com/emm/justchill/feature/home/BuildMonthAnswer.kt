package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.limit.LeftToSpend
import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import kotlinx.datetime.LocalDate

internal fun buildMonthAnswer(
    today: LocalDate,
    month: YearMonth,
    ledger: MonthLedger.Noted,
    limit: LimitOfMonth,
): MonthAnswer {
    val byDay = MonthByDay(month, ledger.monthAndMonthBefore)
    val monthBefore = MonthByDay(month.previous(), ledger.monthAndMonthBefore)
    val isClosed: Boolean = month < YearMonth.of(today)
    val limitInForce: Money? = (limit as? LimitOfMonth.Answered)?.amount

    return MonthAnswer(
        today = today,
        month = month,
        spend = byDay.spend,
        income = byDay.income,
        net = byDay.net,
        runningSpend = byDay.runningSpendUntil(today),
        reference = when {
            limit is LimitOfMonth.Unreadable -> LineReference.UnreadableLimit(
                isRetrying = limit.isRetrying,
                isFirstDayOfLedger = ledger.isOnItsFirstDay(today),
            )

            limitInForce != null -> limitReference(today, LeftToSpend(limitInForce, byDay), ledger)

            isClosed -> closedReference(byDay, monthBefore, ledger)

            else -> currentReference(today, byDay, monthBefore, ledger)
        },
    )
}

private fun limitReference(today: LocalDate, left: LeftToSpend, ledger: MonthLedger.Noted): LineReference =
    LineReference.Limit(
        leftToSpend = left,
        perDay = left.perDay(today)?.takeUnless { perDay: Money -> perDay == Money.Zero },
        isFirstDayOfLedger = ledger.isOnItsFirstDay(today),
    )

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

    ledger.isOnItsFirstDay(today) -> LineReference.FirstDayOfLedger

    else -> LineReference.NothingToCompare
}

private fun MonthLedger.Noted.isOnItsFirstDay(today: LocalDate): Boolean = firstDay == today && lastDay == today

private fun LocalDate.sameDayIn(month: YearMonth): LocalDate =
    month.dates().let { dates: List<LocalDate> -> dates.getOrElse(day - 1) { dates.last() } }
