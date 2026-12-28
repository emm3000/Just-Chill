package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Undo

class DefaultLoanUndoRepository(private val localDataSource: LoanUndoLocalDataSource) : LoanUndoRepository {

    override suspend fun undoSave(saved: Loan): Unit = safeDbWrite {
        localDataSource.undoSave(saved)
    }

    override suspend fun deleteWithUndo(loanId: LoanId): Undo {
        val deleted: DeletedLoan = safeDbWrite { localDataSource.delete(loanId.value) }
        return Undo { safeDbWrite { localDataSource.bringBack(deleted) } }
    }
}
