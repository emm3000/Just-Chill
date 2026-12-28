package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository

class FakeTransactionUndoRepository : TransactionUndoRepository {

    val undoOfDelete: RecordingUndo = RecordingUndo()

    val undoneSaves: MutableList<Pair<TransactionId, TransactionInsert>> = mutableListOf()

    val deletedIds: MutableList<TransactionId> = mutableListOf()

    var refusal: DomainException? = null

    override suspend fun undoSave(transactionId: TransactionId, saved: TransactionInsert) {
        refusal?.let { throw it }
        undoneSaves += transactionId to saved
    }

    override suspend fun deleteWithUndo(transactionId: TransactionId): Undo {
        refusal?.let { throw it }
        deletedIds += transactionId
        return undoOfDelete
    }
}
