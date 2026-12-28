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

class HomeViewModel(private val transactionRepository: TransactionRepository, private val todayFlow: TodayFlow) :
    MviViewModel<HomeUiState, HomeIntent, Nothing>(HomeUiState(openedOn = todayFlow.today())) {

    private val answerRead = RestartableRead(::readAnswer)

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.ScreenShown, HomeIntent.RetryClicked -> answerRead.restartIfStopped()
        }
    }

    private fun readAnswer(): Job {
        updateState { copy(openedOn = todayFlow.today(), isRetrying = hasReadFailed) }
        return todayFlow()
            .flatMapLatest(::answersOn)
            .onEach { answer: MonthAnswer ->
                updateState { copy(answer = answer, hasReadFailed = false, isRetrying = false) }
            }
            .launchSafeIn(
                onError = { _: DomainException ->
                    updateState { copy(hasReadFailed = true, isRetrying = false) }
                    null
                },
            )
    }

    private fun answersOn(today: LocalDate): Flow<MonthAnswer> {
        val month: YearMonth = YearMonth.of(today)
        return combine(
            transactionRepository.allInRange(month.previous().startInclusiveDay(), month.endExclusiveDay()),
            transactionRepository.observeTotals(),
        ) { transactions: List<Transaction>, totals: TransactionTotals ->
            buildMonthAnswer(today = today, transactions = transactions, ledgerSize = totals.movementCount)
        }
    }
}
