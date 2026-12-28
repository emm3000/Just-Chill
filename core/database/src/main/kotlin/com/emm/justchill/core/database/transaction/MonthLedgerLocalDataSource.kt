package com.emm.justchill.core.database.transaction

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.CompleteTransactionsByDateRange
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MonthLedgerLocalDataSource(private val ledger: LedgerDatabase) {

    fun observe(month: YearMonth): Flow<MonthLedger> = ledger
        .observe({ monthAndMonthBefore(month) }) { rows: Query<CompleteTransactionsByDateRange> -> rows }
        .map { rows: Query<CompleteTransactionsByDateRange> ->
            ledger.onIo { readWithFirstAndLast(rows).toDomain() }
        }
}

private fun JustChillDatabase.monthAndMonthBefore(month: YearMonth): Query<CompleteTransactionsByDateRange> =
    transactionsQueries.completeTransactionsByDateRange(
        month.previous().startInclusiveDay(),
        month.endExclusiveDay(),
    )

private fun JustChillDatabase.readWithFirstAndLast(rows: Query<CompleteTransactionsByDateRange>): MonthLedgerEntity =
    transactionWithResult {
        MonthLedgerEntity(
            firstOccurredAt = transactionsQueries.firstOccurredAt().executeAsOneOrNull(),
            lastOccurredAt = transactionsQueries.lastOccurredAt().executeAsOneOrNull(),
            monthAndMonthBefore = rows.executeAsList().map(CompleteTransactionsByDateRange::asEntity),
        )
    }
