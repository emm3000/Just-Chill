package com.emm.justchill.core.domain.report

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository

private const val PERCENT_MULTIPLIER: Long = 100L

class GetSavingsRateUseCase(private val transactionStatsRepository: TransactionStatsRepository) {

    suspend operator fun invoke(currentMonth: YearMonth, months: Int = 6): SavingsRate {
        val span = buildSpan(currentMonth, months * 2)
        val priorWindow = span.take(months)
        val currentWindow = span.drop(months)

        val totalIncomeCurrent = currentWindow.fold(Money.Zero) { acc, m -> acc + m.income }
        val totalExpenseCurrent = currentWindow.fold(Money.Zero) { acc, m -> acc + m.expense }
        val totalIncomePrior = priorWindow.fold(Money.Zero) { acc, m -> acc + m.income }

        val currentRatePercent: Int? = savingsRate(totalIncomeCurrent, totalExpenseCurrent)
        val priorRatePercent: Int? = savingsRate(
            totalIncomePrior,
            priorWindow.fold(Money.Zero) { acc, m -> acc + m.expense },
        )

        val deltaPoints: Int? = pointsBetween(currentRatePercent, priorRatePercent)

        val monthsWithData = currentWindow.count { it.income.cents > 0 || it.expense.cents > 0 }

        return SavingsRate(
            currentRatePercent = currentRatePercent,
            deltaPointsVsPrior = deltaPoints,
            monthly = currentWindow,
            averageIncome = averageOver(totalIncomeCurrent, monthsWithData),
            averageExpense = averageOver(totalExpenseCurrent, monthsWithData),
            monthsWithData = monthsWithData,
        )
    }

    private fun averageOver(total: Money, monthsWithData: Int): Money =
        if (monthsWithData == 0) Money.Zero else Money(total.cents / monthsWithData)

    private suspend fun buildSpan(endMonthInclusive: YearMonth, months: Int): List<MonthlyTotal> {
        val yearMonths = YearMonth.windowEndingAt(endMonthInclusive, months)
        val slices = transactionStatsRepository.monthlyAmountByCategoryForRanges(yearMonths.map { it.range() })
        return yearMonths.mapIndexed { index, ym ->
            val slice = slices.getOrElse(index) { MonthCategoryAmounts.Empty }
            MonthlyTotal(
                yearMonth = ym,
                income = slice.income.total(),
                expense = slice.expense.total(),
            )
        }
    }

    private fun List<CategoryAmount>.total(): Money = fold(Money.Zero) { acc, item -> acc + item.amount }

    private fun pointsBetween(currentRatePercent: Int?, priorRatePercent: Int?): Int? {
        if (currentRatePercent == null || priorRatePercent == null) return null
        return currentRatePercent - priorRatePercent
    }

    private fun savingsRate(income: Money, expense: Money): Int? {
        if (income.cents == 0L) return null
        val roundedDown: Long = ((income.cents - expense.cents) * PERCENT_MULTIPLIER).floorDiv(income.cents)
        return roundedDown.coerceAtLeast(Int.MIN_VALUE.toLong()).toInt()
    }
}
