package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Undo

class DefaultLoanPaymentUndoRepository(private val localDataSource: LoanPaymentUndoLocalDataSource) :
    LoanPaymentUndoRepository {

    override suspend fun undoSave(savedTogether: List<LoanPayment>): Unit = safeDbWrite {
        localDataSource.undoSave(savedTogether)
    }

    override suspend fun deleteWithUndo(loanPaymentId: LoanPaymentId): Undo {
        val deleted: DeletedLoanPayment = safeDbWrite { localDataSource.delete(loanPaymentId.value) }
        return Undo { safeDbWrite { localDataSource.bringBack(deleted) } }
    }
}
