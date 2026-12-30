package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.feature.transaction.FakeTransactionRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf

internal class PadTransactions : TransactionRepository by FakeTransactionRepository(flowOf(emptyList())) {

    val written: MutableList<TransactionInsert> = mutableListOf()
    val rows: MutableMap<TransactionId, TransactionInsert> = mutableMapOf()
    private val firstWritten: MutableMap<TransactionId, TransactionInsert> = mutableMapOf()
    var refusals: Int = 0
    var gate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert) {
        gate.await()
        if (refusals > 0) {
            refusals--
            throw DomainException.DatabaseError(IllegalStateException("locked"), isDefect = false)
        }
        if (rows[transactionId] != firstWritten[transactionId]) {
            throw DomainException.ValidationError("already noted", ValidationCode.MovementAlreadyNoted)
        }
        written += transactionInsert
        firstWritten[transactionId] = transactionInsert
        rows[transactionId] = transactionInsert
    }
}
