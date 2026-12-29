package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.LoansWithPerson

sealed interface OwedLoans {

    data object Loading : OwedLoans

    data object Unread : OwedLoans

    data class Loaded(val loans: LoansWithPerson) : OwedLoans
}
