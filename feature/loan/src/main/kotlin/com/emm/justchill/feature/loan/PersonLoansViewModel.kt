package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.flow.onEach

class PersonLoansViewModel(personKey: String, personName: String, loanRepository: LoanRepository) :
    MviViewModel<PersonLoansUiState, PersonLoansIntent, PersonLoansEffect>(
        PersonLoansUiState(personName = personName),
    ) {

    init {
        loanRepository.loansWithBalance(personKey)
            .onEach { balances ->
                updateState {
                    copy(
                        isLoaded = true,
                        personName = balances.firstOrNull()?.loan?.personName ?: currentState.personName,
                        totals = balances.personTotals(),
                        loans = balances.toUi(),
                    )
                }
            }
            .launchSafeIn(
                onError = { e ->
                    updateState { copy(hasReadFailed = true) }
                    PersonLoansEffect.ShowError(e.toUserMessage())
                },
            )
    }

    override fun onIntent(intent: PersonLoansIntent) {
        when (intent) {
            is PersonLoansIntent.OnLoanClick -> sendEffect(PersonLoansEffect.NavigateToLoanDetail(intent.loanId))
        }
    }
}
