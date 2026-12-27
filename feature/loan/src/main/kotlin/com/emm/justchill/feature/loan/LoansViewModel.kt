package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.loan.toUi
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.flow.onEach

class LoansViewModel(loanRepository: LoanRepository) :
    MviViewModel<LoansUiState, LoansIntent, LoansEffect>(LoansUiState()) {

    init {
        loanRepository.balancesByPerson()
            .onEach { balances -> updateState { copy(isLoaded = true, people = balances.toUi()) } }
            .launchSafeIn(
                onError = { e ->
                    updateState { copy(hasReadFailed = true) }
                    LoansEffect.ShowError(e.toUserMessage())
                },
            )
    }

    override fun onIntent(intent: LoansIntent) {
        when (intent) {
            is LoansIntent.OnPersonClick -> {
                sendEffect(LoansEffect.NavigateToPerson(intent.personKey, intent.personName))
            }

            LoansIntent.OnAddLoanClick -> sendEffect(LoansEffect.NavigateToAddLoan)
        }
    }
}
