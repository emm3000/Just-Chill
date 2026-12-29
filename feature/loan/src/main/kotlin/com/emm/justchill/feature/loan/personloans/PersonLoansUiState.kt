package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.balancesByDirection
import com.emm.justchill.core.domain.loan.remaining
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.loan.FailedRead
import kotlinx.datetime.LocalDate

data class PersonLoansUiState(
    val personName: String,
    val direction: LoanDirection,
    val today: LocalDate,
    val loans: List<LoanWithPayments>? = null,
    val failedRead: FailedRead? = null,
    val requestDraft: PaymentRequestDraft? = null,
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
            ?.let { personPaymentRequest(personName, openLoans, today) }

    val requestText: String?
        get() = requestDraft?.let { draft -> draft.typedText ?: paymentRequest }

    fun messageToSend(typedText: String?): String? {
        val isBeingChanged: Boolean = requestDraft?.isBeingChanged ?: return null
        val message: String? = typedText?.takeIf { isBeingChanged } ?: requestText
        return message?.takeIf(String::isNotBlank)
    }

    private val openLoans: List<LoanBalance>
        get() = inDirection.map(LoanWithPayments::balance).filter { it.remaining != Money.Zero }
}

internal fun PersonLoansUiState.withoutAStaleRequest(): PersonLoansUiState =
    if (paymentRequest == null) copy(requestDraft = null) else this
