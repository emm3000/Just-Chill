package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

internal data class LedgerRows(val subject: RowsSubject, val transactions: List<TransactionWithCategory>) {

    fun toListSlice(today: LocalDate): ListSlice = ListSlice(
        subject = subject,
        days = transactions.toDayGroups(today),
        summary = if (subject.month != null) transactions.toMonthSummary() else null,
    )
}

internal fun TransactionRepository.rowsOf(subject: RowsSubject): Flow<List<TransactionWithCategory>> =
    if (subject.month != null) {
        fetchAllWithCategoryInRange(subject.month.startInclusiveDay(), subject.month.endExclusiveDay())
    } else {
        searchWithCategory(subject.filter)
    }

private fun List<TransactionWithCategory>.toMonthSummary(): MonthSummaryUi {
    var incomeCents: Long = 0L
    var spendCents: Long = 0L
    forEach { transaction ->
        when (transaction.type) {
            TransactionType.Income -> incomeCents += transaction.amount.cents
            TransactionType.Spend -> spendCents += transaction.amount.cents
        }
    }
    return MonthSummaryUi(income = Money(incomeCents), spend = Money(spendCents))
}
