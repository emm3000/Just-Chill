package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.loan.FailedRead
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.onEach

class LoansViewModel(private val personBalanceRepository: PersonBalanceRepository, private val todayFlow: TodayFlow) :
    MviViewModel<LoansUiState, LoansIntent, LoansEffect>(LoansUiState(today = todayFlow.today())) {

    private val balancesRead: RestartableRead = RestartableRead(::readBalances)

    init {
        followToday()
    }

    private fun followToday(): Job = todayFlow()
        .onEach { today -> updateState { copy(today = today) } }
        .launchSafeIn(onError = { null })

    private fun readBalances(): Job = personBalanceRepository.balancesInBothDirections()
        .onEach { balances -> updateState { copy(balances = balances, failedRead = null) } }
        .launchSafeIn(
            onError = {
                updateState { copy(failedRead = FailedRead.Stopped) }
                null
            },
        )

    private fun readAgainIfFailed() {
        if (currentState.failedRead != FailedRead.Stopped) return
        updateState { copy(failedRead = FailedRead.Retrying) }
        balancesRead.restartIfStopped()
    }

    override fun onIntent(intent: LoansIntent) {
        when (intent) {
            LoansIntent.ScreenShown, LoansIntent.RetryClicked -> readAgainIfFailed()

            LoansIntent.AddLoanClicked -> sendEffect(LoansEffect.NavigateToAddLoan)

            is LoansIntent.PersonClicked -> {
                sendEffect(LoansEffect.NavigateToPerson(intent.personKey, intent.personName, intent.direction))
            }
        }
    }
}
