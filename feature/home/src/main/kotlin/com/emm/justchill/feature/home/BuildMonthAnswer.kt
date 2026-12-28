package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.DatedAmount
import kotlinx.datetime.LocalDate

internal fun buildMonthAnswer(today: LocalDate, transactions: List<DatedAmount>, ledgerSize: Long): MonthAnswer {
    val month = MonthByDay(YearMonth.of(today), transactions)
    val monthBefore = MonthByDay(month.month.previous(), transactions)
    val firstDay: LocalDate? = transactions.onlyDate().takeIf { transactions.size.toLong() == ledgerSize }
    val monthUntilToday: ClosedRange<LocalDate> = month.month.dates().first()..today

    return MonthAnswer(
        today = today,
        spend = month.spend,
        income = month.income,
        net = month.net,
        runningSpend = month.runningSpendUntil(today),
        reference = when {
            monthBefore.spend != Money.Zero -> monthBefore.asReferenceOf(month, today)

            firstDay != null && firstDay in monthUntilToday -> LineReference.FirstDayOfLedger(
                firstDay,
            )

            else -> LineReference.NothingToCompare
        },
    )
}

private fun List<DatedAmount>.onlyDate(): LocalDate? =
    map { transaction: DatedAmount -> transaction.occurredAt.date }.distinct().singleOrNull()

private fun MonthByDay.asReferenceOf(month: MonthByDay, today: LocalDate): LineReference.MonthBefore =
    LineReference.MonthBefore(
        month = this.month,
        runningSpend = runningSpend.take(month.runningSpend.size),
        difference = month.spendDifferenceUntil(today, this),
    )
