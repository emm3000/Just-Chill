package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.Money

data class SavedPayment(
    val direction: LoanDirection,
    val amount: Money,
    val personName: String,
    val undoable: List<LoanPayment>?,
)
