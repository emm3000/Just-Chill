package com.emm.justchill.shell

import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import kotlinx.coroutines.CompletableDeferred

internal class HeldTransactionRepository(
    private val stored: TransactionRepository,
    private val release: CompletableDeferred<Unit>,
) : TransactionRepository by stored {

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert) {
        release.await()
        stored.create(transactionId, transactionInsert)
    }
}
