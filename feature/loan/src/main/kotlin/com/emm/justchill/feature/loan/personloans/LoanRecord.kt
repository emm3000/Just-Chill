package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId

sealed interface LoanRecord {

    data class Debt(val loanId: LoanId) : LoanRecord

    data class Payment(val paymentId: LoanPaymentId) : LoanRecord
}
