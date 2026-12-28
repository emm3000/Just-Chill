package com.emm.justchill.core.domain.transaction

import kotlinx.coroutines.flow.Flow

interface TransactionSearchRepository {

    fun observe(filter: TransactionFilter): Flow<FoundTransactions>
}
