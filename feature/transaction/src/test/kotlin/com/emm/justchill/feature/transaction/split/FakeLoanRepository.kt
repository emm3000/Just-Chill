package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.LoanId
import kotlinx.coroutines.flow.Flow

private const val OUTSIDE_THE_SPLIT: String = "the split only asks who has borrowed before"

internal class FakeLoanRepository(private val balances: Flow<List<PersonBalance>>) : LoanRepository {

    override fun balancesByPerson(): Flow<List<PersonBalance>> = balances

    override fun loansWithBalance(personKey: String): Flow<List<LoanBalance>> = error(OUTSIDE_THE_SPLIT)

    override fun byId(loanId: LoanId): Flow<Loan?> = error(OUTSIDE_THE_SPLIT)

    override suspend fun create(loan: Loan): Unit = error(OUTSIDE_THE_SPLIT)

    override suspend fun update(loan: Loan): Unit = error(OUTSIDE_THE_SPLIT)

    override suspend fun delete(loanId: LoanId): Unit = error(OUTSIDE_THE_SPLIT)
}
