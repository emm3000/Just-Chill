package com.emm.justchill.feature.loan.loans

import com.emm.justchill.feature.loan.FailedRead

sealed interface LoansPageUi {

    data object Loading : LoansPageUi

    data class Unreadable(val isRetrying: Boolean) : LoansPageUi

    data object Empty : LoansPageUi

    data class People(val balances: PeopleBalancesUi, val failedRead: FailedRead?) : LoansPageUi
}
