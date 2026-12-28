package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.loan.toUi
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.onEach

class LoansViewModel(private val loanRepository: LoanRepository) :
    MviViewModel<LoansUiState, LoansIntent, LoansEffect>(LoansUiState()) {

    private var isShown: Boolean = true
    private var loansRead: Job = readLoans()

    private fun readLoans(): Job = loanRepository.balancesByPerson()
        .onEach { balances -> updateState { copy(isLoaded = true, hasReadFailed = false, people = balances.toUi()) } }
        .launchSafeIn(
            onError = { error: DomainException ->
                updateState { copy(hasReadFailed = true) }
                if (isShown) LoansEffect.ShowError(error.toUserMessage()) else null
            },
        )

    private fun onScreenVisibilityChanged(isShown: Boolean) {
        this.isShown = isShown
        if (isShown) readAgainIfFailed()
    }

    private fun readAgainIfFailed() {
        if (currentState.hasReadFailed && !loansRead.isActive) loansRead = readLoans()
    }

    override fun onIntent(intent: LoansIntent) {
        when (intent) {
            is LoansIntent.ScreenVisibilityChanged -> onScreenVisibilityChanged(intent.isShown)

            is LoansIntent.OnPersonClick -> {
                sendEffect(LoansEffect.NavigateToPerson(intent.personKey, intent.personName))
            }

            LoansIntent.OnAddLoanClick -> sendEffect(LoansEffect.NavigateToAddLoan)
        }
    }
}
