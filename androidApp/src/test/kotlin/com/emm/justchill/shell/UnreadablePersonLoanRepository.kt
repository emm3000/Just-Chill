package com.emm.justchill.shell

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

internal class UnreadablePersonLoanRepository : LoanRepository {

    override fun balancesByPerson(): Flow<List<PersonBalance>> =
        flowOf(listOf(PersonBalance(personKey = "ana", personName = "Ana", remaining = Money(20_000L))))

    override fun loansWithBalance(personKey: String): Flow<List<LoanBalance>> = failedRead()

    override fun byId(loanId: LoanId): Flow<Loan?> = failedRead()

    override suspend fun create(loan: Loan): Unit = error("Nothing is lent in this test")

    override suspend fun update(loan: Loan): Unit = error("Nothing is lent in this test")

    override suspend fun delete(loanId: LoanId): Unit = error("Nothing is lent in this test")

    private fun failedRead(): Flow<Nothing> =
        flow { throw DomainException.DatabaseReadError(IllegalStateException("disk I/O error")) }
}
