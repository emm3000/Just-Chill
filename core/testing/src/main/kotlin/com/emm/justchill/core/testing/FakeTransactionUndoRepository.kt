package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository

private const val ENTITY: String = "Transaction"

class FakeTransactionUndoRepository : TransactionUndoRepository {

    val undoneSaves: MutableList<Pair<TransactionId, TransactionInsert>> = mutableListOf()

    val undoOfDeletes: MutableMap<TransactionId, RecordingUndo> = mutableMapOf()

    var refusal: DomainException? = null

    override suspend fun undoSave(transactionId: TransactionId, saved: TransactionInsert) {
        refusal?.let { throw it }
        if (isSaveUndone(transactionId) || transactionId in undoOfDeletes) throw DomainException.UndoRefused(ENTITY)
        undoneSaves += transactionId to saved
    }

    override suspend fun deleteWithUndo(transactionId: TransactionId): Undo {
        refusal?.let { throw it }
        val isStillDeleted: Boolean = undoOfDeletes[transactionId]?.hasRun == false
        if (isStillDeleted || isSaveUndone(transactionId)) throw DomainException.NotFound(ENTITY)
        return RecordingUndo(ENTITY).also { undo: RecordingUndo -> undoOfDeletes[transactionId] = undo }
    }

    private fun isSaveUndone(transactionId: TransactionId): Boolean =
        undoneSaves.any { (undoneId: TransactionId, _: TransactionInsert) -> undoneId == transactionId }
}
