package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Undo

interface LoanUndoRepository {

    suspend fun undoSave(saved: Loan)

    suspend fun deleteWithUndo(loanId: LoanId): Undo
}
