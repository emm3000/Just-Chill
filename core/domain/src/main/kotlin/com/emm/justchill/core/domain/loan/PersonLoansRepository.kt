package com.emm.justchill.core.domain.loan

import kotlinx.coroutines.flow.Flow

interface PersonLoansRepository {

    fun loansInBothDirections(personKey: String): Flow<List<LoanWithPayments>>
}
