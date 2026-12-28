package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException

private const val ENTITY: String = "Loan"

class FakeLoanUndoRepository : LoanUndoRepository {

    val undoneSaves: MutableList<Loan> = mutableListOf()

    val undoOfDeletes: MutableMap<LoanId, RecordingUndo> = mutableMapOf()

    var refusal: DomainException? = null

    override suspend fun undoSave(saved: Loan) {
        refusal?.let { throw it }
        if (isSaveUndone(saved.id) || saved.id in undoOfDeletes) throw DomainException.UndoRefused(ENTITY)
        undoneSaves += saved
    }

    override suspend fun deleteWithUndo(loanId: LoanId): Undo {
        refusal?.let { throw it }
        val isStillDeleted: Boolean = undoOfDeletes[loanId]?.hasRun == false
        if (isStillDeleted || isSaveUndone(loanId)) throw DomainException.NotFound(ENTITY)
        return RecordingUndo(ENTITY).also { undo: RecordingUndo -> undoOfDeletes[loanId] = undo }
    }

    private fun isSaveUndone(loanId: LoanId): Boolean = undoneSaves.any { undone: Loan -> undone.id == loanId }
}
