package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

class HomeViewModel(
    private val monthLedgerRepository: MonthLedgerRepository,
    private val monthlyLimitRepository: MonthlyLimitRepository,
    private val limitOffer: LimitOffer,
    private val todayFlow: TodayFlow,
) : MviViewModel<HomeUiState, HomeIntent, Nothing>(HomeUiState(today = todayFlow.today())) {

    private val chosenClosedMonth: MutableStateFlow<YearMonth?> = MutableStateFlow(null)
    private val limitOfMonth: MutableStateFlow<LimitOfMonth?> = MutableStateFlow(null)
    private val limitRead = RestartableRead(::readLimit)
    private val pageRead = RestartableRead(::readPage)

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.ScreenShown, HomeIntent.RetryClicked -> readAgain()
            HomeIntent.MonthTitleClicked -> updateState { copy(isMonthSheetOpen = true) }
            HomeIntent.MonthSheetDismissed -> updateState { copy(isMonthSheetOpen = false) }
            HomeIntent.ClosedMonthLeft -> showMonth(YearMonth.of(todayFlow.today()))
            HomeIntent.CopyTold -> updateState { copy(isCopyHosted = isLedgerEmpty) }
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
        limitOfMonth.update { read: LimitOfMonth? -> read.takeUnless { it is LimitOfMonth.Unreadable } }
        readAgain()
    }

    private fun readAgain() {
        limitRead.restartIfStopped()
        pageRead.restartIfStopped()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun readLimit(): Job {
        limitOfMonth.update { read: LimitOfMonth? ->
            when (read) {
                is LimitOfMonth.Unreadable -> read.copy(isRetrying = true)
                is LimitOfMonth.Answered, null -> read
            }
        }
        return combine(todayFlow(), chosenClosedMonth, ::monthShownOn)
            .distinctUntilChanged()
            .flatMapLatest { month: YearMonth -> observeLimitOf(month, monthlyLimitRepository, limitOffer) }
            .onEach { read: LimitOfMonth.Answered -> limitOfMonth.value = read }
            .launchSafeIn(
                onError = { _: DomainException ->
                    limitOfMonth.value = LimitOfMonth.Unreadable()
                    null
                },
            )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun readPage(): Job {
        val today: LocalDate = todayFlow.today()
        updateState { beingReadOn(today, month = monthShownOn(today, chosenClosedMonth.value)) }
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
        val limit: Flow<LimitOfMonth> =
            limitOfMonth.filterNotNull().filter { read: LimitOfMonth -> read.answersFor(month) }
        return combine(monthLedgerRepository.observe(month), limit) { ledger: MonthLedger, read: LimitOfMonth ->
            buildHomePage(today, month, ledger, read)
        }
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
                isCopyHosted = isCopyHosted || isLedgerEmpty,
            )
        }
    }
}

private fun monthShownOn(today: LocalDate, closedMonth: YearMonth?): YearMonth =
    minOf(closedMonth ?: YearMonth.of(today), YearMonth.of(today))
