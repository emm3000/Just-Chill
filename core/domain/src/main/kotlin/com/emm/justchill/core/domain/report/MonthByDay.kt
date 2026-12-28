package com.emm.justchill.core.domain.report

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.DatedAmount
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDate

data class MonthByDay(val month: YearMonth, private val transactions: List<DatedAmount>) {

    private val dates: List<LocalDate> = month.dates()

    private val ownTransactions: List<DatedAmount> =
        transactions.filter { transaction: DatedAmount -> YearMonth.of(transaction.occurredAt.date) == month }

    val income: Money = ownTransactions.totalOf(TransactionType.Income)

    val spend: Money = ownTransactions.totalOf(TransactionType.Spend)

    val net: Money = income - spend

    val spendByDay: List<Money> = ownTransactions
        .groupBy { transaction: DatedAmount -> transaction.occurredAt.date }
        .let { byDate: Map<LocalDate, List<DatedAmount>> ->
            dates.map { date: LocalDate -> byDate[date].orEmpty().totalOf(TransactionType.Spend) }
        }

    val runningSpend: List<Money> = spendByDay.runningReduce(Money::plus)

    fun runningSpendUntil(today: LocalDate): List<Money> = runningSpend.take(daysUntil(today))

    fun spendDifferenceUntil(today: LocalDate, monthBefore: MonthByDay): Money {
        val days: Int = daysUntil(today)
        return spendOfFirst(days) - monthBefore.spendOfFirst(days)
    }

    private fun daysUntil(today: LocalDate): Int = dates.count { date: LocalDate -> date <= today }

    private fun spendOfFirst(days: Int): Money = spendByDay.take(days).fold(Money.Zero, Money::plus)
}

private fun List<DatedAmount>.totalOf(type: TransactionType): Money = Money(
    filter { transaction: DatedAmount -> transaction.type == type }
        .sumOf { transaction: DatedAmount -> transaction.amount.cents },
)
