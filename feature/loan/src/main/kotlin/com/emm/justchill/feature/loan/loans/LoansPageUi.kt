package com.emm.justchill.feature.loan.loans

sealed interface LoansPageUi {

    data object Loading : LoansPageUi

    data class Unreadable(val isRetrying: Boolean) : LoansPageUi

    data object Empty : LoansPageUi

    data class People(val balances: PeopleBalancesUi, val failedRead: FailedRead?) : LoansPageUi
}
