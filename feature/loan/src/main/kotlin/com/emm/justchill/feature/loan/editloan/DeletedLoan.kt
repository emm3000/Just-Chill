package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Undo

data class DeletedLoan(val loan: Loan, val paymentCount: Int, val undo: Undo)
