package com.emm.justchill.feature.loan.personloans

data class LoanEventUi(
    val key: String,
    val loanId: String,
    val title: String,
    val secondLine: String,
    val amount: String,
    val spokenAmount: String,
    val isMoneyReceived: Boolean,
)
