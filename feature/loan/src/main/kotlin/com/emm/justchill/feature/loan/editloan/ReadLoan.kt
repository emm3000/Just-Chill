package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment

data class ReadLoan(val stored: Loan?, val payments: List<LoanPayment>, val balances: List<DirectedPersonBalance>)
