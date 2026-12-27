package com.emm.justchill.shell

import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.testing.RecoveringRead
import kotlinx.coroutines.flow.Flow

internal class RecoveringLoanRepository(private val balances: RecoveringRead<List<PersonBalance>>) :
    LoanRepository by UnreadablePersonLoanRepository() {

    override fun balancesByPerson(): Flow<List<PersonBalance>> = balances.read()
}
