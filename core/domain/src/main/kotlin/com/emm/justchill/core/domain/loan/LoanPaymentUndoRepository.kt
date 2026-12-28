package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Undo

interface LoanPaymentUndoRepository {

    suspend fun undoSave(savedTogether: List<LoanPayment>)

    suspend fun deleteWithUndo(loanPaymentId: LoanPaymentId): Undo
}
