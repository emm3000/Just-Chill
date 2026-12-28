package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate

fun monthLedgerOf(month: YearMonth, transactions: List<TransactionWithCategory>): MonthLedger {
    val days: List<LocalDate> = transactions.map { transaction -> transaction.occurredAt.date }
    if (days.isEmpty()) return MonthLedger.Empty

    return MonthLedger.Noted(
        firstDay = days.min(),
        lastDay = days.max(),
        monthAndMonthBefore = transactions.filter { transaction ->
            YearMonth.of(transaction.occurredAt.date) in listOf(month.previous(), month)
        },
    )
}
