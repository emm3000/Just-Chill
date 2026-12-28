package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

private const val AFTER_ANY_MOVEMENT: String = "9999-12-31"

class HomeViewModel(private val transactionRepository: TransactionRepository, private val todayFlow: TodayFlow) :
    MviViewModel<HomeUiState, HomeIntent, Nothing>(HomeUiState(openedOn = todayFlow.today())) {

    private val answerRead = RestartableRead(::readAnswer)

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.ScreenShown, HomeIntent.RetryClicked -> answerRead.restartIfStopped()
        }
    }

    private fun readAnswer(): Job {
        updateState { copy(openedOn = todayFlow.today(), failure = failure?.copy(isRetrying = true)) }
        return todayFlow()
            .flatMapLatest(::answersOn)
            .onEach { answer: MonthAnswer ->
                updateState { copy(answer = answer, failure = null) }
            }
            .launchSafeIn(
                onError = { _: DomainException ->
                    updateState { copy(failure = ReadFailure()) }
                    null
                },
            )
    }

    private fun answersOn(today: LocalDate): Flow<MonthAnswer> {
        val monthBefore: YearMonth = YearMonth.of(today).previous()
        return combine(
            transactionRepository.allInRange(monthBefore.startInclusiveDay(), AFTER_ANY_MOVEMENT),
            transactionRepository.observeTotals(),
        ) { sinceMonthBefore: List<Transaction>, totals: TransactionTotals ->
            buildMonthAnswer(today = today, sinceMonthBefore = sinceMonthBefore, ledgerSize = totals.movementCount)
        }
    }
}
