package com.emm.justchill.shell

import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.RecoveringRead
import kotlinx.coroutines.flow.Flow

internal class RecoveringMonthRepository(
    ledger: TransactionRepository,
    private val rows: RecoveringRead<List<TransactionWithCategory>>,
    private val totals: RecoveringRead<TransactionTotals>,
) : TransactionRepository by ledger {

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> = rows.read()

    override fun observeTotals(): Flow<TransactionTotals> = totals.read()
}
