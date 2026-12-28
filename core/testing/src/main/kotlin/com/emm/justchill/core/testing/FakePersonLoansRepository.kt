package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import kotlinx.coroutines.flow.Flow

class FakePersonLoansRepository(var read: (String) -> Flow<List<LoanWithPayments>>) : PersonLoansRepository {

    override fun loansInBothDirections(personKey: String): Flow<List<LoanWithPayments>> = read(personKey)
}
