package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.shared.AccountId

class TransactionStatsLocalDataSource(private val ledger: LedgerDatabase) {

    suspend fun lastUsedAccountId(): AccountId? = ledger.onIo {
        transactionsQueries.lastUsedAccountId().executeAsOneOrNull()?.let(::AccountId)
    }
}
