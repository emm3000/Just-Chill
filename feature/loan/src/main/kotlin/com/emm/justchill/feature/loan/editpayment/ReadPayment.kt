package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.Money

data class ReadPayment(val stored: LoanPayment, val loan: Loan, val paidByTheOthers: Money)
