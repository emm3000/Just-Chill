package com.emm.justchill.core.domain.loan

data class DirectedPersonBalance(
    val personKey: String,
    val personName: String,
    val direction: LoanDirection,
    val status: PersonBalanceStatus,
)
