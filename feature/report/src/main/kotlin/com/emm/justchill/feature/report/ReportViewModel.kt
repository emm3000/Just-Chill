package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

class ReportViewModel(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val monthLedgerRepository: MonthLedgerRepository,
    private val monthlyLimitRepository: MonthlyLimitRepository,
    private val todayFlow: TodayFlow,
) : MviViewModel<ReportUiState, ReportIntent, ReportEffect>(
    ReportUiState(month = YearMonth.of(todayFlow.today()), currentMonth = YearMonth.of(todayFlow.today())),
) {

    private var requestedMonth: YearMonth = currentState.month
    private val pageRead = RestartableRead(::readRequestedMonth)

    override fun onIntent(intent: ReportIntent): Unit = when (intent) {
        ReportIntent.ScreenShown, ReportIntent.RetryClicked -> pageRead.restartIfStopped()
        ReportIntent.ScreenHidden -> pageRead.stop()
        ReportIntent.ShareClicked -> shareReport()
        ReportIntent.MonthTitleClicked -> openMonthSheet()
        ReportIntent.MonthSheetDismissed -> updateState { copy(isMonthSheetOpen = false) }
        is ReportIntent.MonthSelected -> selectMonth(intent.month)
    }

    private fun openMonthSheet() {
        updateState { copy(isMonthSheetOpen = true) }
        launchSafe(
            onError = { _: DomainException ->
                updateState { copy(firstMonth = firstMonth ?: month) }
                null
            },
        ) {
            val ledger: MonthLedger = monthLedgerRepository.observe(currentState.month).first()
            val firstMonth: YearMonth? = (ledger as? MonthLedger.Noted)?.let { YearMonth.of(it.firstDay) }
            updateState { copy(firstMonth = firstMonth ?: month) }
        }
    }

    private fun selectMonth(month: YearMonth) {
        pageRead.stop()
        requestedMonth = month
        pageRead.restartIfStopped()
    }

    private fun readRequestedMonth(): Job {
        updateState { waitingFor(requestedMonth) }
        return read(requestedMonth)
    }

    private fun read(month: YearMonth): Job = todayFlow()
        .flatMapLatest { today: LocalDate ->
            pagesOf(month, today).onEach { page: ReportPage ->
                updateState { copy(month = month, currentMonth = YearMonth.of(today), page = page) }
            }
        }
        .launchSafeIn(onError = { _: DomainException -> showFailure(month) })

    private fun pagesOf(month: YearMonth, today: LocalDate): Flow<ReportPage> {
        val window: List<YearMonth> = monthsToCompare(month)
        return combine(
            ledgersOrNullWhenEmpty(window, today),
            limitsOf(window),
            accountRepository.all(),
        ) { ledger: ComparedLedger?, limits: Map<YearMonth, Money?>, accounts: List<Account> ->
            if (ledger == null) return@combine ReportPage.EmptyLedger

            ReportPage.Loaded(ledger.toMonthReport(month, limits, accounts))
        }
    }

    private fun ledgersOrNullWhenEmpty(window: List<YearMonth>, today: LocalDate): Flow<ComparedLedger?> =
        transactionRepository
            .fetchAllWithCategoryInRange(window.first().startInclusiveDay(), window.last().endExclusiveDay())
            .map { transactions: List<TransactionWithCategory> ->
                if (transactions.isEmpty() && isLedgerEmpty()) return@map null

                ComparedLedger(
                    transactions = transactions,
                    notedMonths = transactionRepository.monthsSinceTheFirstMovement(window, transactions),
                    today = today,
                )
            }

    private suspend fun isLedgerEmpty(): Boolean = transactionRepository.observeTotals().first().movementCount == 0L

    private fun limitsOf(months: List<YearMonth>): Flow<Map<YearMonth, Money?>> = combine(
        months.map { month: YearMonth ->
            monthlyLimitRepository.inForceIn(month).map { limit: Money? -> month to limit }
        },
    ) { limits: Array<Pair<YearMonth, Money?>> -> limits.toMap() }

    private fun showFailure(month: YearMonth): ReportEffect? {
        val currentMonth: YearMonth = YearMonth.of(todayFlow.today())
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

private fun ReportUiState.waitingFor(requestedMonth: YearMonth): ReportUiState =
    if (requestedMonth == month) copy(page = page.beingRetried()) else leavingRetry(requestedMonth)

private fun ReportPage.beingRetried(): ReportPage = when (this) {
    is ReportPage.Failed -> copy(isRetrying = true)
    is ReportPage.Loaded -> beingRetried()
    ReportPage.Loading, ReportPage.EmptyLedger -> this
}

private fun ReportPage.Loaded.beingRetried(): ReportPage.Loaded =
    if (freshness == ReportFreshness.UpToDate) this else copy(freshness = ReportFreshness.RetryingOutdated)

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
