package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

class HomeViewModel(
    private val monthLedgerRepository: MonthLedgerRepository,
    private val monthlyLimitRepository: MonthlyLimitRepository,
    private val limitOffer: LimitOffer,
    private val todayFlow: TodayFlow,
) : MviViewModel<HomeUiState, HomeIntent, Nothing>(HomeUiState(today = todayFlow.today())) {

    private val chosenClosedMonth: MutableStateFlow<YearMonth?> = MutableStateFlow(null)
    private val pageRead = RestartableRead(::readPage)

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.ScreenShown, HomeIntent.RetryClicked -> pageRead.restartIfStopped()
            HomeIntent.MonthTitleClicked -> updateState { copy(isMonthSheetOpen = true) }
            HomeIntent.MonthSheetDismissed -> updateState { copy(isMonthSheetOpen = false) }
            HomeIntent.ClosedMonthLeft -> showMonth(YearMonth.of(todayFlow.today()))
            HomeIntent.LimitOfferDeclined -> limitOffer.declineLimitOffer()
            is HomeIntent.MovementSaved -> showMonth(intent.month)
            is HomeIntent.MonthPicked -> showMonth(intent.month)
            is HomeIntent.DayPicked -> leaveSheetFor(intent.day)
        }
    }

    private fun leaveSheetFor(day: LocalDate) {
        updateState { copy(isMonthSheetOpen = false) }
        showMonth(YearMonth.of(day))
    }

    private fun showMonth(month: YearMonth) {
        if (month == currentState.month) return

        chosenClosedMonth.value = month.takeIf { picked: YearMonth -> picked < YearMonth.of(todayFlow.today()) }
        updateState { copy(month = month, failure = null) }
        pageRead.restartIfStopped()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun readPage(): Job {
        updateState { beingReadOn(todayFlow.today()) }
        return combine(todayFlow(), chosenClosedMonth, ::observePage)
            .flatMapLatest { page: Flow<HomePage> -> page }
            .onEach(::showPage)
            .launchSafeIn(
                onError = { _: DomainException ->
                    updateState { copy(failure = ReadFailure()) }
                    null
                },
            )
    }

    private fun observePage(today: LocalDate, closedMonth: YearMonth?): Flow<HomePage> {
        val month: YearMonth = monthShownOn(today, closedMonth)
        return combine(monthLedgerRepository.observe(month), observeLimitOf(month)) {
                ledger: MonthLedger,
                limit: LimitOfMonth,
            ->
            buildHomePage(today, month, ledger, limit)
        }
    }

    private fun observeLimitOf(month: YearMonth): Flow<LimitOfMonth> = combine(
        monthlyLimitRepository.inForceIn(month),
        monthlyLimitRepository.hasEverBeenSet(),
        limitOffer.isLimitOfferDeclined,
    ) { amount: Money?, hasEverBeenSet: Boolean, isDeclined: Boolean ->
        LimitOfMonth(amount = amount, canBeOffered = !hasEverBeenSet && !isDeclined)
    }

    private fun showPage(page: HomePage) {
        val isLedgerEmpty: Boolean = page is HomePage.EmptyLedger
        if (isLedgerEmpty) chosenClosedMonth.value = null
        updateState {
            copy(
                today = page.today,
                month = monthShownOn(page.today, chosenClosedMonth.value),
                lastRead = page,
                failure = null,
                isMonthSheetOpen = isMonthSheetOpen && !isLedgerEmpty,
            )
        }
    }

    private fun HomeUiState.beingReadOn(today: LocalDate): HomeUiState {
        val retried: HomeUiState = copy(failure = failure?.copy(isRetrying = true))
        if (page != null) return retried

        return retried.copy(today = today, month = monthShownOn(today, chosenClosedMonth.value))
    }
}

private fun monthShownOn(today: LocalDate, closedMonth: YearMonth?): YearMonth =
    minOf(closedMonth ?: YearMonth.of(today), YearMonth.of(today))
