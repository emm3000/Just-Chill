package com.emm.justchill.feature.report

import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.domain.report.CategoryAggregate
import com.emm.justchill.core.domain.report.CategoryAmount
import com.emm.justchill.core.domain.report.GetMonthlyAmountByCategoryUseCase
import com.emm.justchill.core.domain.report.GetMonthlyComparisonUseCase
import com.emm.justchill.core.domain.report.GetMonthlySectionStatsUseCase
import com.emm.justchill.core.domain.report.GetSavingsRateUseCase
import com.emm.justchill.core.domain.report.GetTopCategoriesOverMonthsUseCase
import com.emm.justchill.core.domain.report.MonthlyComparison
import com.emm.justchill.core.domain.report.MonthlySectionStats
import com.emm.justchill.core.domain.report.SavingsRate
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.monthAbbrevLabel
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlin.math.abs

const val TRENDS_WINDOW_MONTHS = 6
private const val MONTHS_FOR_A_MEANINGFUL_TREND = 3
private const val TOP_EXPENSES_SHOWN = 3

class ReportViewModel(
    private val getMonthlyAmountByCategory: GetMonthlyAmountByCategoryUseCase,
    private val getMonthlyComparison: GetMonthlyComparisonUseCase,
    private val getMonthlySectionStats: GetMonthlySectionStatsUseCase,
    private val getSavingsRate: GetSavingsRateUseCase,
    private val getTopCategories: GetTopCategoriesOverMonthsUseCase,
    todayFlow: TodayFlow,
) : MviViewModel<ReportUiState, ReportIntent, ReportEffect>(
    ReportUiState(
        month = YearMonth.of(todayFlow.today()),
        isCurrentMonth = true,
        selectedType = TransactionType.Spend,
    ),
) {

    private val calendarMonth: StateFlow<YearMonth> = todayFlow()
        .map { date -> YearMonth.of(date) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, YearMonth.of(todayFlow.today()))

    private var requestedMonth: YearMonth = currentState.month
    private var requestedType: TransactionType = currentState.selectedType
    private var reportJob: Job? = null
    private var trendsJob: Job? = null

    init {
        calendarMonth
            .drop(1)
            .onEach {
                updateState { copy(isCurrentMonth = isCurrent(month), trends = TrendsUiData()) }
                reloadTrends()
            }
            .launchSafeIn(onError = { e -> ReportEffect.ShowError(e.toUserMessage()) })
    }

    override fun onIntent(intent: ReportIntent) = when (intent) {
        ReportIntent.ScreenShown -> onScreenShown()
        ReportIntent.PreviousMonth -> showMonth(requestedMonth.previous())
        ReportIntent.NextMonth -> showMonth(requestedMonth.next())
        ReportIntent.JumpToCurrent -> showMonth(calendarMonth.value)
        is ReportIntent.SelectMonth -> showMonth(intent.month)
        is ReportIntent.SelectType -> onSelectType(intent.type)
        is ReportIntent.SelectTab -> onSelectTab(intent.tab)
        ReportIntent.ShareReport -> buildAndShareReport()
        ReportIntent.OnMonthSheetRequested -> updateState { copy(showMonthSheet = true) }
        ReportIntent.OnMonthSheetDismissed -> updateState { copy(showMonthSheet = false) }
    }

    private fun onScreenShown() {
        reloadReport()
        reloadTrends()
    }

    private fun onSelectType(type: TransactionType) {
        requestedType = type
        reloadReport()
    }

    private fun onSelectTab(tab: ReportTab) {
        updateState { copy(selectedTab = tab) }
        when (tab) {
            ReportTab.Month -> reloadReport()
            ReportTab.Trends -> reloadTrends()
        }
    }

    private fun showMonth(month: YearMonth) {
        requestedMonth = month
        reloadReport()
    }

    private fun isCurrent(month: YearMonth): Boolean = month == calendarMonth.value

    private fun reloadReport() {
        reportJob?.cancel()
        val month: YearMonth = requestedMonth
        val type: TransactionType = requestedType
        reportJob = launchSafe(onError = ::onReportFailed) {
            val incomeAmounts: List<CategoryAmount> = getMonthlyAmountByCategory(month, TransactionType.Income)
            val spendAmounts: List<CategoryAmount> = getMonthlyAmountByCategory(month, TransactionType.Spend)
            val isMonthEmpty: Boolean = incomeAmounts.isEmpty() && spendAmounts.isEmpty()

            val amounts: List<CategoryAmount> = if (type == TransactionType.Income) incomeAmounts else spendAmounts
            val comparison: MonthlyComparison? = getMonthlyComparison(month, type)
            val stats: MonthlySectionStats = getMonthlySectionStats(month, type)

            val total: Money = amounts.fold(Money.Zero) { acc, item -> acc + item.amount }

            val comparisonText: String? = comparison?.let { "vs ${month.previous().monthLabel()}" }
            val deltaCents: Long? = comparison?.absoluteDelta?.cents
            val comparisonAmountFormatted: String? = deltaCents?.let { cents -> formatSoles(abs(cents)) }
            val comparisonExactFormatted: String? = deltaCents?.let { cents -> formatSolesWithDecimals(abs(cents)) }
            val directionUp: Boolean? = deltaCents?.takeIf { cents -> cents != 0L }?.let { cents -> cents > 0 }
            val isPositive: Boolean? = directionUp?.let { up -> up == (type == TransactionType.Income) }

            val shares: List<CategoryShare> = buildShares(amounts, total)

            updateState {
                copy(
                    month = month,
                    isCurrentMonth = isCurrent(month),
                    selectedType = type,
                    isLoaded = true,
                    totalFormatted = formatSolesWithDecimals(total.cents),
                    comparisonText = comparisonText,
                    comparisonDirectionUp = directionUp,
                    comparisonIsPositive = isPositive,
                    comparisonAmountFormatted = comparisonAmountFormatted,
                    comparisonExactFormatted = comparisonExactFormatted,
                    comparisonPercent = comparison?.let { abs(it.deltaPercent) } ?: 0,
                    shares = shares,
                    isEmpty = amounts.isEmpty(),
                    isMonthEmpty = isMonthEmpty,
                    movementCount = stats.movementCount,
                    averageFormatted = formatSoles(stats.averageAmount.cents),
                )
            }
        }
    }

    private fun onReportFailed(error: DomainException): ReportEffect {
        requestedMonth = currentState.month
        requestedType = currentState.selectedType
        return ReportEffect.ShowError(error.toUserMessage())
    }

    private fun reloadTrends() {
        trendsJob?.cancel()
        trendsJob = launchSafe(onError = { e -> ReportEffect.ShowError(e.toUserMessage()) }) {
            val currentMonthOfThisPass: YearMonth = calendarMonth.value

            val savingsRate: SavingsRate = getSavingsRate(currentMonthOfThisPass, months = TRENDS_WINDOW_MONTHS)
            val topExpenses: List<CategoryAggregate> = getTopCategories(
                TransactionType.Spend,
                currentMonthOfThisPass,
                months = TRENDS_WINDOW_MONTHS,
                topN = TOP_EXPENSES_SHOWN,
            )

            val isEarlyState: Boolean = savingsRate.monthsWithData < MONTHS_FOR_A_MEANINGFUL_TREND

            val deltaPoints: Int? = savingsRate.deltaPointsVsPrior
            val deltaText: String? = deltaPoints?.let { points -> "${abs(points)} pts" }
            val deltaIsPositive: Boolean? = deltaPoints?.takeIf { points -> points != 0 }?.let { points -> points > 0 }

            val contextSentence: String = savingsSentence(
                ratePercent = savingsRate.currentRatePercent,
                deltaPoints = deltaPoints,
            )

            val tallestBarCents: Long = savingsRate.monthly
                .maxOfOrNull { total -> maxOf(total.income.cents, total.expense.cents) }
                ?: 0L
            val barItems: List<MonthlyBarItem> = savingsRate.monthly.map { m ->
                MonthlyBarItem(
                    monthName = m.yearMonth.monthLabel(),
                    monthShortLabel = m.yearMonth.monthAbbrevLabel(),
                    isCurrentMonth = m.yearMonth == currentMonthOfThisPass,
                    incomeAmount = m.income.cents,
                    expenseAmount = m.expense.cents,
                    incomeFormatted = formatSoles(m.income.cents),
                    expenseFormatted = formatSoles(m.expense.cents),
                    incomeFraction = barFraction(m.income.cents, tallestBarCents),
                    expenseFraction = barFraction(m.expense.cents, tallestBarCents),
                )
            }

            val topItems: List<TopCategoryItem> = topExpenses.map { it.toTopCategoryItem() }

            updateState {
                copy(
                    isCurrentMonth = month == currentMonthOfThisPass,
                    trends = TrendsUiData(
                        isLoaded = true,
                        savingsRatePercent = savingsRate.currentRatePercent,
                        deltaText = deltaText,
                        deltaIsPositive = deltaIsPositive,
                        contextSentence = contextSentence,
                        monthlyBars = barItems,
                        averageIncomeFormatted = formatSoles(savingsRate.averageIncome.cents),
                        averageExpenseFormatted = formatSoles(savingsRate.averageExpense.cents),
                        topExpenses = topItems,
                        isEarlyState = isEarlyState,
                    ),
                )
            }
        }
    }

    private fun buildAndShareReport() {
        val state: ReportUiState = currentState
        val text: String = when (state.selectedTab) {
            ReportTab.Month -> ReportShareFormatter.buildMonthShareText(state)
            ReportTab.Trends -> ReportShareFormatter.buildTrendsShareText(state)
        }
        sendEffect(ReportEffect.ShareReport(text))
    }
}
