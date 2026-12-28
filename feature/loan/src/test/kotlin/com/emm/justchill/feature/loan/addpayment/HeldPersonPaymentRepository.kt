package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.testing.FakePersonPaymentRepository
import kotlinx.coroutines.CompletableDeferred

internal class HeldPersonPaymentRepository(private val stored: FakePersonPaymentRepository) :
    PersonPaymentRepository by stored {

    var gate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    override suspend fun createTogether(loanPayments: List<LoanPayment>, shownLoans: LoansWithPerson) {
        gate.await()
        stored.createTogether(loanPayments, shownLoans)
    }
}
