package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.safeDbRead
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository

class DefaultTransactionStatsRepository(private val localDataSource: TransactionStatsLocalDataSource) :
    TransactionStatsRepository {

    override suspend fun lastUsedAccountId(): AccountId? = safeDbRead {
        localDataSource.lastUsedAccountId()
    }
}
