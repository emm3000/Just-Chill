package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach

class HomeViewModel(private val transactionRepository: TransactionRepository, private val todayFlow: TodayFlow) :
    MviViewModel<HomeUiState, HomeIntent, Nothing>(HomeUiState(openedOn = todayFlow.today())) {

    private val pageRead = RestartableRead(::readPage)

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.ScreenShown, HomeIntent.RetryClicked -> pageRead.restartIfStopped()
        }
    }

    private fun readPage(): Job {
        updateState { copy(openedOn = todayFlow.today(), failure = failure?.copy(isRetrying = true)) }
        return combine(todayFlow(), transactionRepository.fetchAllWithCategory(), ::buildHomePage)
            .onEach { page: HomePage ->
                updateState { copy(page = page, failure = null) }
            }
            .launchSafeIn(
                onError = { _: DomainException ->
                    updateState { copy(failure = ReadFailure()) }
                    null
                },
            )
    }
}
