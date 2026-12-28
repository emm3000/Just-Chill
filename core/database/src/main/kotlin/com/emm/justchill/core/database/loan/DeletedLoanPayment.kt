package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.Loans

internal data class DeletedLoanPayment(val payment: Loan_payments, val loan: Loans?, val ledgerStamp: Long)
