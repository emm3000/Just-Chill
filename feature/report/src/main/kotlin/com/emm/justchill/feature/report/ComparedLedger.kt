package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate

internal class ComparedLedger(
    val transactions: List<TransactionWithCategory>,
    val notedMonths: List<YearMonth>,
    val today: LocalDate,
) {

    fun spendDifferenceWithMonthBefore(month: YearMonth, own: List<TransactionWithCategory>): Money? {
        val current = MonthByDay(month, own)
        val before = MonthByDay(month.previous(), own)
        return when (month.timingFrom(YearMonth.of(today))) {
            MonthTiming.Closed -> if (before.month in notedMonths) current.spend - before.spend else null

            MonthTiming.Current ->
                if (hadBegunByThisDayOf(before.month)) current.spendDifferenceUntil(today, before) else null

            MonthTiming.Ahead -> null
        }
    }

    private fun hadBegunByThisDayOf(month: YearMonth): Boolean = when (month) {
        notedMonths.firstOrNull() -> transactions.of(month).any { it.occurredAt.day <= today.day }
        else -> month in notedMonths
    }
}

internal fun List<TransactionWithCategory>.of(month: YearMonth): List<TransactionWithCategory> =
    filter { transaction: TransactionWithCategory -> YearMonth.of(transaction.occurredAt.date) == month }
