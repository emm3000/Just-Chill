package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.FindStoppedCopiesUseCase
import com.emm.justchill.core.domain.shared.backup.StoppedCopies
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val QUICKEST_TAP: Duration = 300.milliseconds

class HomeViewModel(
    private val monthLedgerRepository: MonthLedgerRepository,
    private val monthlyLimitRepository: MonthlyLimitRepository,
    private val limitOffer: LimitOffer,
    private val todayFlow: TodayFlow,
    private val findStoppedCopies: FindStoppedCopiesUseCase,
) : MviViewModel<HomeUiState, HomeIntent, Nothing>(HomeUiState(today = todayFlow.today())) {

    private val chosenClosedMonth: MutableStateFlow<YearMonth?> = MutableStateFlow(null)
    private val pageRead = RestartableRead(::readPage)

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.RetryClicked -> readAgainIfStopped()

            HomeIntent.ScreenShown -> {
                readAgainIfStopped()
                tellIfCopiesHaveStopped()
            }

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
        updateState { copy(month = month, hasFailedRead = false) }
        readAgainIfStopped()
    }

    private fun readAgainIfStopped() {
        if (currentState.page !is HomePage.Read) showLoading()
        pageRead.restartIfStopped()
    }

    private fun tellIfCopiesHaveStopped() {
        launchSafe(
            onError = {
                updateState { copy(stoppedCopies = null) }
                null
            },
        ) {
            coroutineScope {
                val untilATapCanLand: Job = launch { waitUntilATapCanLand() }
                val stoppedCopies: StoppedCopies? = findStoppedCopies()
                if (untilATapCanLand.isActive) updateState { copy(stoppedCopies = stoppedCopies) }
                untilATapCanLand.cancel()
            }
        }
    }

    private suspend fun waitUntilATapCanLand() {
        state.first { shown: HomeUiState -> shown.page != HomePage.Loading }
        delay(QUICKEST_TAP)
    }

    private fun showLoading() {
        val today: LocalDate = todayFlow.today()
        updateState {
            copy(today = today, month = monthShownOn(today, chosenClosedMonth.value), hasFailedRead = false)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun readPage(): Job = combine(todayFlow(), chosenClosedMonth, ::observePage)
        .flatMapLatest { page: Flow<HomePage.Read> -> page }
        .onEach(::showPage)
        .launchSafeIn(
            onError = { _: DomainException ->
                updateState { copy(hasFailedRead = true) }
                null
            },
        )

    private fun observePage(today: LocalDate, closedMonth: YearMonth?): Flow<HomePage.Read> {
        val month: YearMonth = monthShownOn(today, closedMonth)
        return combine(
            monthLedgerRepository.observe(month),
            observeLimitOf(month, monthlyLimitRepository, limitOffer),
        ) { ledger: MonthLedger, limit: LimitOfMonth -> buildHomePage(today, month, ledger, limit) }
    }

    private fun showPage(page: HomePage.Read) {
        val isLedgerEmpty: Boolean = page is HomePage.EmptyLedger
        if (isLedgerEmpty) chosenClosedMonth.value = null
        updateState {
            copy(
                today = page.today,
                month = monthShownOn(page.today, chosenClosedMonth.value),
                lastRead = page,
                hasFailedRead = false,
                isMonthSheetOpen = isMonthSheetOpen && !isLedgerEmpty,
            )
        }
    }
}

private fun monthShownOn(today: LocalDate, closedMonth: YearMonth?): YearMonth =
    minOf(closedMonth ?: YearMonth.of(today), YearMonth.of(today))
