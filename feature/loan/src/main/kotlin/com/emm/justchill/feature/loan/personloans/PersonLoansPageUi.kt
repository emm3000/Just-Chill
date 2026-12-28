package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.feature.loan.FailedRead

sealed interface PersonLoansPageUi {

    data object Loading : PersonLoansPageUi

    data class Unreadable(val isRetrying: Boolean) : PersonLoansPageUi

    data object Empty : PersonLoansPageUi

    data class Loans(
        val answer: PersonAnswerUi,
        val otherDirection: OtherDirectionUi?,
        val events: List<LoanEventUi>,
        val failedRead: FailedRead?,
    ) : PersonLoansPageUi
}
