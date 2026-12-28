package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate

data class MonthDayUi(
    val date: LocalDate,
    val title: String,
    val spend: Money?,
    val transactions: List<DayTransactionUi>,
)

internal fun List<TransactionWithCategory>.daysOf(month: YearMonth, today: LocalDate): List<MonthDayUi> =
    filter { transaction -> YearMonth.of(transaction.occurredAt.date) == month }
        .sortedWith(newestFirst)
        .groupBy { transaction -> transaction.occurredAt.date }
        .map { (date: LocalDate, transactions: List<TransactionWithCategory>) ->
            MonthDayUi(
                date = date,
                title = dayTitle(date, today),
                spend = transactions.spendOrNull(),
                transactions = transactions.map(TransactionWithCategory::toDayTransactionUi),
            )
        }

private val newestFirst: Comparator<TransactionWithCategory> =
    compareByDescending<TransactionWithCategory> { transaction -> transaction.occurredAt }
        .thenBy { transaction -> transaction.transactionId.value }

private fun List<TransactionWithCategory>.spendOrNull(): Money? =
    filter { transaction -> transaction.type == TransactionType.Spend }
        .map(TransactionWithCategory::amount)
        .reduceOrNull(Money::plus)
