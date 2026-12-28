package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository

class DefaultTransactionUndoRepository(private val localDataSource: TransactionUndoLocalDataSource) :
    TransactionUndoRepository {

    override suspend fun undoSave(transactionId: TransactionId, saved: TransactionInsert): Unit = safeDbWrite {
        localDataSource.undoSave(transactionId.value, saved)
    }

    override suspend fun deleteWithUndo(transactionId: TransactionId): Undo {
        val deleted: DeletedTransaction = safeDbWrite { localDataSource.delete(transactionId.value) }
        return Undo { safeDbWrite { localDataSource.bringBack(deleted) } }
    }
}
