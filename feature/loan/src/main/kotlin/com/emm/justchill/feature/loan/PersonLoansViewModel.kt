package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.onEach

class PersonLoansViewModel(
    private val personKey: String,
    personName: String,
    private val loanRepository: LoanRepository,
) : MviViewModel<PersonLoansUiState, PersonLoansIntent, PersonLoansEffect>(
    PersonLoansUiState(personName = personName),
) {

    private var isShown: Boolean = true
    private var isShareSheetOpen: Boolean = false
    private var loansRead: Job = readLoans()

    private fun readLoans(): Job = loanRepository.loansWithBalance(personKey)
        .onEach { balances ->
            updateState {
                copy(
                    isLoaded = true,
                    hasReadFailed = false,
                    personName = balances.firstOrNull()?.loan?.personName ?: currentState.personName,
                    totals = balances.personTotals(),
                    loans = balances.toUi(),
                )
            }
        }
        .launchSafeIn(
            onError = { error: DomainException ->
                updateState { copy(hasReadFailed = true) }
                if (isShown) PersonLoansEffect.ShowError(error.toUserMessage()) else null
            },
        )

    private fun onScreenVisibilityChanged(isShown: Boolean) {
        this.isShown = isShown
        if (isShown) readAgainIfFailed()
    }

    private fun readAgainIfFailed() {
        if (currentState.hasReadFailed && !loansRead.isActive) loansRead = readLoans()
    }

    override fun onIntent(intent: PersonLoansIntent) {
        when (intent) {
            is PersonLoansIntent.ScreenVisibilityChanged -> onScreenVisibilityChanged(intent.isShown)

            PersonLoansIntent.ScreenResumed -> isShareSheetOpen = false

            PersonLoansIntent.OnPaymentRequestClick -> {
                currentState.shareablePaymentRequest?.takeUnless { isShareSheetOpen }?.let { message ->
                    isShareSheetOpen = true
                    sendEffect(PersonLoansEffect.SharePaymentRequest(message))
                }
            }

            is PersonLoansIntent.OnLoanClick -> sendEffect(PersonLoansEffect.NavigateToLoanDetail(intent.loanId))
        }
    }
}
