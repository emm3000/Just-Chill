package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.testing.FakePersonPaymentRepository
import com.emm.justchill.feature.loan.FakeLoanPaymentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal class PaymentsSavedByThePad(private val saved: FakePersonPaymentRepository) :
    LoanPaymentRepository by FakeLoanPaymentRepository() {

    override fun byId(loanPaymentId: LoanPaymentId): Flow<LoanPayment?> = flow {
        emit(saved.savedTogether.flatten().find { payment: LoanPayment -> payment.id == loanPaymentId })
    }
}
