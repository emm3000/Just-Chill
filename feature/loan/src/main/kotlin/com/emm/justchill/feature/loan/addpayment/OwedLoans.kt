package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.LoansWithPerson

sealed interface OwedLoans {

    data object Loading : OwedLoans

    data class Unread(val isRetrying: Boolean) : OwedLoans

    data class Loaded(val loans: LoansWithPerson) : OwedLoans
}
