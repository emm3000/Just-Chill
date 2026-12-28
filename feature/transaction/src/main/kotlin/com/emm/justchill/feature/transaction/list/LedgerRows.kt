package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

internal data class LedgerRows(val subject: RowsSubject, val transactions: List<TransactionWithCategory>) {

    fun toListSlice(today: LocalDate): ListSlice = ListSlice(
        subject = subject,
        days = transactions.toDayGroups(today),
        summary = subject.month?.let { month: YearMonth -> transactions.toMonthSummary(month) },
    )
}

internal fun TransactionRepository.rowsOf(subject: RowsSubject): Flow<List<TransactionWithCategory>> =
    if (subject.month != null) {
        fetchAllWithCategoryInRange(subject.month.startInclusiveDay(), subject.month.endExclusiveDay())
    } else {
        searchWithCategory(subject.filter)
    }

private fun List<TransactionWithCategory>.toMonthSummary(month: YearMonth): MonthSummaryUi {
    val monthByDay: MonthByDay = MonthByDay(month, this)
    return MonthSummaryUi(income = monthByDay.income, spend = monthByDay.spend)
}
