package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.domain.transaction.FoundTransactions
import com.emm.justchill.core.domain.transaction.SEARCH_RESULT_LIMIT
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionSearchRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DefaultTransactionSearchRepository(private val localDataSource: TransactionLocalDataSource) :
    TransactionSearchRepository {

    override fun observe(filter: TransactionFilter): Flow<FoundTransactions> =
        localDataSource.newestMatches(filter, rowLimit = SEARCH_RESULT_LIMIT + 1)
            .map(::leavingOutPastTheLimit)
            .catchAsDomainException()
}

private fun leavingOutPastTheLimit(matches: List<TransactionWithCategory>): FoundTransactions = FoundTransactions(
    newest = matches.take(SEARCH_RESULT_LIMIT),
    newestLeftOutOn = matches.getOrNull(SEARCH_RESULT_LIMIT)?.occurredAt?.date,
)
