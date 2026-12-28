package com.emm.justchill.core.domain.loan

import kotlinx.coroutines.flow.Flow

interface PersonPaymentRepository {

    fun loansWithPerson(personKey: String, direction: LoanDirection): Flow<LoansWithPerson>

    suspend fun createTogether(loanPayments: List<LoanPayment>, shownLoans: LoansWithPerson)
}
