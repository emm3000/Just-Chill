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
        updateState { copy(isRetrying = true) }
        readRequestedMonth()
    }

    private fun loadMonth() {
        updateState {
            copy(page = if (page == ReportPage.Failed) ReportPage.Loading else page, isRetrying = false)
        }
        readRequestedMonth()
    }

    private fun readRequestedMonth() {
        val month: YearMonth = requestedMonth
        val today: LocalDate = todayFlow.today()
        loadJob?.cancel()
        loadJob = launchSafe(onError = { showFailure(month, today) }) {
            val page: ReportPage = readPage(month, today)
            updateState {
                copy(month = month, currentMonth = YearMonth.of(today), page = page, isRetrying = false)
            }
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
        updateState {
            val shown: ReportPage.Loaded? = (page as? ReportPage.Loaded)?.takeIf { it.report.month == month }
            copy(
                month = month,
                currentMonth = YearMonth.of(today),
                page = shown?.copy(isOutdated = true) ?: ReportPage.Failed,
                isRetrying = false,
            )
        }
        return null
    }

    private fun shareReport() {
        val loaded: ReportPage.Loaded = currentState.page as? ReportPage.Loaded ?: return
        sendEffect(ReportEffect.ShareReport(reportShareText(loaded.report)))
    }
}
