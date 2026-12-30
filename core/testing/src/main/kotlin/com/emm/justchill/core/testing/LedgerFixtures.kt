package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot

val EMPTY_LEDGER: LocalSnapshot = LocalSnapshot(
    accounts = emptyList(),
    categories = emptyList(),
    transactions = emptyList(),
    recurringMovements = emptyList(),
    loanDirections = LoanDirection.entries.toSet(),
    loans = emptyList(),
    loanPayments = emptyList(),
    monthlyLimits = emptyList(),
)
