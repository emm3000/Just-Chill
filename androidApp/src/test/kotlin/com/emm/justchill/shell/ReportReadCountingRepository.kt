package com.emm.justchill.shell

import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart

internal class ReportReadCountingRepository(
    private val ledger: TransactionRepository,
    private val reads: OpenReportReads,
) : TransactionRepository by ledger {

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> = ledger.fetchAllWithCategoryInRange(startInclusive, endExclusive)
        .onStart { reads.opened(startInclusive) }
        .onCompletion { reads.closed(startInclusive) }
}
