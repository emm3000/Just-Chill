package com.emm.justchill.core.domain.loan

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

internal class RecordingPersonPaymentRepository(private val failure: Exception? = null) : PersonPaymentRepository {

    val written: MutableList<WrittenTogether> = mutableListOf()

    override fun loansWithPerson(personKey: String, direction: LoanDirection): Flow<LoansWithPerson> = emptyFlow()

    override suspend fun createTogether(loanPayments: List<LoanPayment>, shownLoans: LoansWithPerson) {
        failure?.let { throw it }
        written += WrittenTogether(loanPayments, shownLoans)
    }

    data class WrittenTogether(val loanPayments: List<LoanPayment>, val shownLoans: LoansWithPerson)
}
