package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.Flow

class FakePersonPaymentRepository(var read: (String, LoanDirection) -> Flow<LoansWithPerson>) :
    PersonPaymentRepository {

    val savedTogether: MutableList<List<LoanPayment>> = mutableListOf()

    var refusal: DomainException? = null

    override fun loansWithPerson(personKey: String, direction: LoanDirection): Flow<LoansWithPerson> =
        read(personKey, direction)

    override suspend fun createTogether(loanPayments: List<LoanPayment>, shownLoans: LoansWithPerson) {
        refusal?.let { throw it }
        savedTogether += listOf(loanPayments)
    }
}
