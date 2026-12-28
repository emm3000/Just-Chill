package com.emm.justchill.core.domain.loan

import kotlinx.datetime.LocalDate

data class LoanWithLastPayment(val balance: LoanBalance, val lastPaidOn: LocalDate?)
