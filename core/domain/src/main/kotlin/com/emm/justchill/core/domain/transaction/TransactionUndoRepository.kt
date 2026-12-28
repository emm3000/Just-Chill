package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.Undo

interface TransactionUndoRepository {

    suspend fun undoSave(transactionId: TransactionId, saved: TransactionInsert)

    suspend fun deleteWithUndo(transactionId: TransactionId): Undo
}
