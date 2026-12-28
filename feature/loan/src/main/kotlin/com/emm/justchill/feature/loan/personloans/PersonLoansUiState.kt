package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.balancesByDirection
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.loan.FailedRead
import com.emm.justchill.feature.loan.paymentRequestMessage
import kotlinx.datetime.LocalDate

data class PersonLoansUiState(
    val personName: String,
    val direction: LoanDirection,
    val today: LocalDate,
    val loans: List<LoanWithPayments>? = null,
    val failedRead: FailedRead? = null,
) : UiState {

    private val inDirection: List<LoanWithPayments> =
        loans.orEmpty().filter { it.balance.loan.direction == direction }

    private val balances: List<DirectedPersonBalance> = loans.orEmpty().balancesByDirection()

    private val openStatus: PersonBalanceStatus.Open?
        get() = balances.find { it.direction == direction }?.status as? PersonBalanceStatus.Open

    val page: PersonLoansPageUi = when {
        loans.isNullOrEmpty() && failedRead != null -> {
            PersonLoansPageUi.Unreadable(isRetrying = failedRead == FailedRead.Retrying)
        }

        loans == null -> PersonLoansPageUi.Loading

        loans.isEmpty() -> PersonLoansPageUi.Empty

        else -> PersonLoansPageUi.Loans(
            summary = personBalanceSummary(
                balances.find { it.direction == direction }?.status,
                inDirection,
                direction,
                today,
            ),
            otherDirection = balances.find { it.direction != direction }
                ?.toOtherDirection(isThisDirectionOpen = openStatus != null, today = today),
            events = inDirection.toEvents(today),
            failedRead = failedRead,
        )
    }

    val paymentRequest: String?
        get() = openStatus
            ?.takeIf { direction == LoanDirection.Lent && failedRead == null }
            ?.let { status -> paymentRequestMessage(formatNeutral(status.remaining.format()), note = null) }

    val oldestOpenLoanId: String?
        get() = inDirection.map { it.balance }
            .filter { it.remaining.cents > 0L }
            .minWithOrNull(compareBy({ it.loan.lentAt }, { it.loan.id.value }))
            ?.loan?.id?.value
}
