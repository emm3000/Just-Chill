package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

class HomeViewModel(private val monthLedgerRepository: MonthLedgerRepository, private val todayFlow: TodayFlow) :
    MviViewModel<HomeUiState, HomeIntent, Nothing>(HomeUiState(openedOn = todayFlow.today())) {

    private val pageRead = RestartableRead(::readPage)

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.ScreenShown, HomeIntent.RetryClicked -> pageRead.restartIfStopped()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun readPage(): Job {
        updateState { copy(openedOn = todayFlow.today(), failure = failure?.copy(isRetrying = true)) }
        return todayFlow()
            .flatMapLatest { today: LocalDate ->
                monthLedgerRepository.observe(YearMonth.of(today))
                    .map { ledger: MonthLedger -> buildHomePage(today, ledger) }
            }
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
