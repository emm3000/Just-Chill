package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.report.CategoryReportRoute
import com.emm.justchill.feature.report.ComparedLedger
import com.emm.justchill.feature.report.ReportFreshness
import com.emm.justchill.feature.report.monthsSinceTheFirstMovement
import com.emm.justchill.feature.report.monthsToCompare
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

class CategoryReportViewModel(
    private val route: CategoryReportRoute,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val todayFlow: TodayFlow,
) : MviViewModel<CategoryReportUiState, CategoryReportIntent, Nothing>(
    CategoryReportUiState(openedAs = route.categoryName),
) {

    private val month: YearMonth = YearMonth(route.year, Month(route.monthNumber))
    private val pageRead = RestartableRead(::readPage)

    override fun onIntent(intent: CategoryReportIntent) {
        when (intent) {
            CategoryReportIntent.ScreenShown, CategoryReportIntent.RetryClicked -> pageRead.restartIfStopped()
        }
    }

    private fun readPage(): Job {
        updateState { copy(page = page.beingRetried()) }
        return todayFlow()
            .flatMapLatest(::pagesOn)
            .onEach { page: CategoryReportPage -> updateState { copy(page = page) } }
            .launchSafeIn(
                onError = { _: DomainException ->
                    updateState { copy(page = page.afterFailedRead(todayFlow.today())) }
                    null
                },
            )
    }

    private fun pagesOn(today: LocalDate): Flow<CategoryReportPage> {
        val window: List<YearMonth> = monthsToCompare(month)
        return combine(
            transactionRepository.fetchAllWithCategoryInRange(
                window.first().startInclusiveDay(),
                month.endExclusiveDay(),
            ),
            categoryRepository.all(),
        ) { transactions: List<TransactionWithCategory>, categories: List<Category> ->
            val category: Category? = categories.firstOrNull { it.categoryId.value == route.categoryId }
            if (route.categoryId != null && category == null) return@combine CategoryReportPage.DeletedCategory

            val ledger = ComparedLedger(
                transactions = transactions,
                notedMonths = transactionRepository.monthsSinceTheFirstMovement(window, transactions),
                today = today,
            )
            CategoryReportPage.Loaded(ledger.toCategoryReport(month, category))
        }
    }
}

private fun CategoryReportPage.beingRetried(): CategoryReportPage = when (this) {
    is CategoryReportPage.Failed -> copy(isRetrying = true)
    is CategoryReportPage.Loaded -> copy(freshness = ReportFreshness.RetryingOutdated)
    CategoryReportPage.Loading, CategoryReportPage.DeletedCategory -> this
}

private fun CategoryReportPage.afterFailedRead(today: LocalDate): CategoryReportPage = when (this) {
    is CategoryReportPage.Loaded -> CategoryReportPage.Loaded(report.asOf(today), ReportFreshness.Outdated)

    is CategoryReportPage.Failed, CategoryReportPage.Loading, CategoryReportPage.DeletedCategory ->
        CategoryReportPage.Failed()
}
