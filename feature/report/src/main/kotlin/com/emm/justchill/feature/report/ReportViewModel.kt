package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

private const val LAST_MONTHS: Int = 6
private const val BEFORE_ANY_MOVEMENT: String = "0001-01-01"

class ReportViewModel(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val todayFlow: TodayFlow,
) : MviViewModel<ReportUiState, ReportIntent, ReportEffect>(
    ReportUiState(month = YearMonth.of(todayFlow.today()), currentMonth = YearMonth.of(todayFlow.today())),
) {

    private var requestedMonth: YearMonth = currentState.month
    private var loadJob: Job? = null

    init {
        todayFlow()
            .drop(1)
            .onEach { loadMonth() }
            .launchSafeIn(onError = { null })
    }

    override fun onIntent(intent: ReportIntent): Unit = when (intent) {
        ReportIntent.ScreenShown -> loadMonth()
        ReportIntent.RetryClicked -> retry()
        ReportIntent.ShareClicked -> shareReport()
        ReportIntent.MonthTitleClicked -> updateState { copy(isMonthSheetOpen = true) }
        ReportIntent.MonthSheetDismissed -> updateState { copy(isMonthSheetOpen = false) }
        is ReportIntent.MonthSelected -> selectMonth(intent.month)
    }

    private fun selectMonth(month: YearMonth) {
        requestedMonth = month
        loadMonth()
    }

    private fun retry() {
        updateState { copy(page = page.beingRetried()) }
        readRequestedMonth()
    }

    private fun loadMonth() {
        updateState { leavingRetry(requestedMonth) }
        readRequestedMonth()
    }

    private fun readRequestedMonth() {
        val month: YearMonth = requestedMonth
        val today: LocalDate = todayFlow.today()
        loadJob?.cancel()
        loadJob = launchSafe(onError = { showFailure(month, today) }) {
            val page: ReportPage = readPage(month, today)
            updateState { copy(month = month, currentMonth = YearMonth.of(today), page = page) }
        }
    }

    private suspend fun readPage(month: YearMonth, today: LocalDate): ReportPage {
        val window: List<YearMonth> = YearMonth.windowEndingAt(month, LAST_MONTHS)
        val transactions: List<TransactionWithCategory> = transactionRepository
            .fetchAllWithCategoryInRange(window.first().startInclusiveDay(), month.endExclusiveDay())
            .first()
        if (transactions.isEmpty() && isLedgerEmpty()) return ReportPage.EmptyLedger

        val accounts: List<Account> = accountRepository.all().first()
        return ReportPage.Loaded(
            transactions.toMonthReport(
                month = month,
                notedMonths = monthsSinceTheFirstMovement(window, transactions),
                today = today,
                accounts = accounts,
            ),
        )
    }

    private suspend fun isLedgerEmpty(): Boolean = transactionRepository.observeTotals().first().movementCount == 0L

    private suspend fun monthsSinceTheFirstMovement(
        window: List<YearMonth>,
        transactions: List<TransactionWithCategory>,
    ): List<YearMonth> {
        val sinceFirstInWindow: List<YearMonth> =
            window.dropWhile { month: YearMonth -> transactions.of(month).isEmpty() }
        if (sinceFirstInWindow.size == window.size) return window

        val hasOlderMovements: Boolean = transactionRepository
            .allInRange(BEFORE_ANY_MOVEMENT, window.first().startInclusiveDay())
            .first()
            .isNotEmpty()
        return if (hasOlderMovements) window else sinceFirstInWindow
    }

    private fun showFailure(month: YearMonth, today: LocalDate): ReportEffect? {
        val currentMonth: YearMonth = YearMonth.of(today)
        updateState {
            copy(month = month, currentMonth = currentMonth, page = page.afterFailedRead(month, currentMonth))
        }
        return null
    }

    private fun shareReport() {
        val loaded: ReportPage.Loaded = currentState.page as? ReportPage.Loaded ?: return
        sendEffect(ReportEffect.ShareReport(reportShareText(loaded.report)))
    }
}

private fun ReportPage.beingRetried(): ReportPage = when (this) {
    is ReportPage.Failed -> copy(isRetrying = true)
    is ReportPage.Loaded -> copy(freshness = ReportFreshness.RetryingOutdated)
    ReportPage.Loading, ReportPage.EmptyLedger -> this
}

private fun ReportUiState.leavingRetry(requestedMonth: YearMonth): ReportUiState = when (page) {
    is ReportPage.Failed, ReportPage.Loading -> copy(month = requestedMonth, page = ReportPage.Loading)
    is ReportPage.Loaded -> copy(page = page.withRetryEnded())
    ReportPage.EmptyLedger -> this
}

private fun ReportPage.Loaded.withRetryEnded(): ReportPage.Loaded =
    if (freshness == ReportFreshness.RetryingOutdated) copy(freshness = ReportFreshness.Outdated) else this

private fun ReportPage.afterFailedRead(month: YearMonth, currentMonth: YearMonth): ReportPage {
    val shown: ReportPage.Loaded = (this as? ReportPage.Loaded)?.takeIf { it.report.month == month }
        ?: return ReportPage.Failed()
    return ReportPage.Loaded(report = shown.report.asOf(currentMonth), freshness = ReportFreshness.Outdated)
}
