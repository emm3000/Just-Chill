package com.emm.justchill.shell

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class UnreadablePeopleLoanRepository : LoanRepository {

    override fun balancesByPerson(): Flow<List<PersonBalance>> = failedRead()

    override fun loansWithBalance(personKey: String): Flow<List<LoanBalance>> = flowOf(emptyList())

    override fun byId(loanId: LoanId): Flow<Loan?> = flowOf(null)

    override suspend fun create(loan: Loan): Unit = Unit

    override suspend fun update(loan: Loan): Unit = Unit

    override suspend fun delete(loanId: LoanId): Unit = Unit
}
