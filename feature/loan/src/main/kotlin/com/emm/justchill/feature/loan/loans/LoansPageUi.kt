package com.emm.justchill.feature.loan.loans

sealed interface LoansPageUi {

    data object Loading : LoansPageUi

    data object Unreadable : LoansPageUi

    data object Empty : LoansPageUi

    data class People(val balances: PeopleBalancesUi, val hasFailedRead: Boolean) : LoansPageUi
}
