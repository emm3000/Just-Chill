package com.emm.justchill.shell

import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.flow.Flow

internal class UnreadablePeopleLoanRepository(stored: LoanRepository) : LoanRepository by stored {

    override fun balancesByPerson(): Flow<List<PersonBalance>> = failedRead()
}
