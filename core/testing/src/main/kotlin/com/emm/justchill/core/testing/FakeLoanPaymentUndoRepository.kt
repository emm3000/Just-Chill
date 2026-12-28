package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException

class FakeLoanPaymentUndoRepository : LoanPaymentUndoRepository {

    val undoOfDelete: RecordingUndo = RecordingUndo()

    val undoneSaves: MutableList<List<LoanPayment>> = mutableListOf()

    val deletedIds: MutableList<LoanPaymentId> = mutableListOf()

    var refusal: DomainException? = null

    override suspend fun undoSave(savedTogether: List<LoanPayment>) {
        refusal?.let { throw it }
        undoneSaves += listOf(savedTogether)
    }

    override suspend fun deleteWithUndo(loanPaymentId: LoanPaymentId): Undo {
        refusal?.let { throw it }
        deletedIds += loanPaymentId
        return undoOfDelete
    }
}
