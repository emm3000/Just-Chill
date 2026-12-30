package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

internal class HeldLoanRepository : LoanRepository {

    val written: MutableList<Loan> = mutableListOf()
    val rows: MutableMap<LoanId, Loan> = mutableMapOf()
    var refusals: Int = 0
    var gate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    override fun byId(loanId: LoanId): Flow<Loan?> = emptyFlow()

    override suspend fun create(loan: Loan) {
        gate.await()
        if (refusals > 0) {
            refusals--
            throw DomainException.DatabaseError(IllegalStateException("locked"), isDefect = false)
        }
        if (rows[loan.id] != written.lastOrNull { it.id == loan.id }) {
            throw DomainException.ValidationError("already noted", ValidationCode.LoanAlreadyNoted)
        }
        written += loan
        rows[loan.id] = loan
    }

    override suspend fun update(loan: Loan): Unit = error("The pad only creates")

    override suspend fun delete(loanId: LoanId): Unit = error("The pad only creates")
}
