package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.DatedAmount
import kotlinx.datetime.LocalDate

internal fun buildMonthAnswer(today: LocalDate, ledger: List<DatedAmount>): MonthAnswer {
    val month = MonthByDay(YearMonth.of(today), ledger)
    val monthBefore = MonthByDay(month.month.previous(), ledger)
    val dates: List<LocalDate> = ledger.map { movement: DatedAmount -> movement.occurredAt.date }

    return MonthAnswer(
        today = today,
        spend = month.spend,
        income = month.income,
        net = month.net,
        runningSpend = month.runningSpendUntil(today),
        reference = when {
            dates.reachBackTo(today.sameDayIn(monthBefore.month)) -> monthBefore.asReferenceOf(month, today)
            dates.all(today::equals) -> LineReference.FirstDayOfLedger
            else -> LineReference.NothingToCompare
        },
    )
}

private fun List<LocalDate>.reachBackTo(date: LocalDate): Boolean = any { day: LocalDate -> day <= date }

private fun LocalDate.sameDayIn(month: YearMonth): LocalDate =
    month.dates().let { dates: List<LocalDate> -> dates.getOrElse(day - 1) { dates.last() } }

private fun MonthByDay.asReferenceOf(month: MonthByDay, today: LocalDate): LineReference.MonthBefore =
    LineReference.MonthBefore(
        month = this.month,
        runningSpend = runningSpend.take(month.runningSpend.size),
        difference = month.spendDifferenceUntil(today, this),
    )
