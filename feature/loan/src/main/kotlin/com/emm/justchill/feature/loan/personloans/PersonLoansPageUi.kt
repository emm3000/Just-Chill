package com.emm.justchill.feature.loan.personloans

sealed interface PersonLoansPageUi {

    data object Loading : PersonLoansPageUi

    data object Unreadable : PersonLoansPageUi

    data object Empty : PersonLoansPageUi

    data class Loans(
        val summary: PersonBalanceSummaryUi,
        val otherDirection: OtherDirectionUi?,
        val events: List<LoanEventUi>,
        val hasFailedRead: Boolean,
    ) : PersonLoansPageUi
}
