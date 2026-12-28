package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.Undo

data class DeletedPayment(val payment: LoanPayment, val loan: Loan, val undo: Undo)
