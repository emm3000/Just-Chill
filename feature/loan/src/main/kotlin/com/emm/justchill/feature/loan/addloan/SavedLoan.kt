package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money

data class SavedLoan(val direction: LoanDirection, val amount: Money, val personName: String, val undoable: Loan?)
