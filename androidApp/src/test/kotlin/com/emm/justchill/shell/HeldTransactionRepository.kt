package com.emm.justchill.shell

import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository

internal class HeldTransactionRepository(private val stored: TransactionRepository, private val answer: HeldAnswer) :
    TransactionRepository by stored {

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert) {
        stored.create(transactionId, transactionInsert)
        answer.awaitRelease()
    }
}
