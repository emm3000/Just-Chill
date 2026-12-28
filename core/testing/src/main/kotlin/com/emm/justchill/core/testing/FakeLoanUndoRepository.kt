package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException

class FakeLoanUndoRepository : LoanUndoRepository {

    val undoOfDelete: RecordingUndo = RecordingUndo()

    val undoneSaves: MutableList<Loan> = mutableListOf()

    val deletedIds: MutableList<LoanId> = mutableListOf()

    var refusal: DomainException? = null

    override suspend fun undoSave(saved: Loan) {
        refusal?.let { throw it }
        undoneSaves += saved
    }

    override suspend fun deleteWithUndo(loanId: LoanId): Undo {
        refusal?.let { throw it }
        deletedIds += loanId
        return undoOfDelete
    }
}
