package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException

private const val ENTITY: String = "LoanPayment"

class FakeLoanPaymentUndoRepository : LoanPaymentUndoRepository {

    val undoneSaves: MutableList<List<LoanPayment>> = mutableListOf()

    val undoOfDeletes: MutableMap<LoanPaymentId, RecordingUndo> = mutableMapOf()

    var refusal: DomainException? = null

    override suspend fun undoSave(savedTogether: List<LoanPayment>) {
        refusal?.let { throw it }
        val isAnyGone: Boolean = savedTogether.any { isSaveUndone(it.id) || it.id in undoOfDeletes }
        if (isAnyGone) throw DomainException.UndoRefused(ENTITY)
        undoneSaves += listOf(savedTogether)
    }

    override suspend fun deleteWithUndo(loanPaymentId: LoanPaymentId): Undo {
        refusal?.let { throw it }
        val isStillDeleted: Boolean = undoOfDeletes[loanPaymentId]?.hasRun == false
        if (isStillDeleted || isSaveUndone(loanPaymentId)) throw DomainException.NotFound(ENTITY)
        return RecordingUndo(ENTITY).also { undo: RecordingUndo -> undoOfDeletes[loanPaymentId] = undo }
    }

    private fun isSaveUndone(loanPaymentId: LoanPaymentId): Boolean =
        undoneSaves.flatten().any { undone: LoanPayment -> undone.id == loanPaymentId }
}
