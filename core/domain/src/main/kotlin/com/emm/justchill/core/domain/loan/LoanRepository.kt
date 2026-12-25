package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import kotlinx.coroutines.flow.Flow

interface LoanRepository {

    fun balancesByPerson(): Flow<List<PersonBalance>>

    fun loansWithBalance(personKey: String): Flow<List<LoanBalance>>

    fun byId(loanId: LoanId): Flow<Loan?>

    suspend fun create(loan: Loan)

    suspend fun update(loan: Loan)

    suspend fun delete(loanId: LoanId)
}
