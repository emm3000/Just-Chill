package com.emm.justchill.feature.home.search

import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.category.ordersByType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.FoundTransactions
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionSearchRepository
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.home.ReadFailure
import com.emm.justchill.feature.home.search.SearchIntent.SheetIntent
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

private const val TYPING_PAUSE_MS: Long = 250L

class SearchViewModel(
    private val transactionSearchRepository: TransactionSearchRepository,
    private val getCategoryOrder: GetCategoryOrderUseCase,
    private val todayFlow: TodayFlow,
) : MviViewModel<SearchUiState, SearchIntent, Nothing>(SearchUiState()) {

    private var resultsRead: Job? = null
    private val categoriesRead = RestartableRead(::readCategories)

    init {
        readResultsOnEachPause()
    }

    override fun onIntent(intent: SearchIntent) {
        when (intent) {
            SearchIntent.ScreenShown, SearchIntent.RetryClicked -> readAgainWhatFailed()
            is SearchIntent.QueryChanged -> updateState { copy(filter = filter.copy(query = intent.query)) }
            SearchIntent.FiltersCleared -> updateState { copy(filter = TransactionFilter(query = filter.query)) }
            is SheetIntent -> onSheetIntent(intent)
        }
    }

    private fun onSheetIntent(intent: SheetIntent) {
        when (intent) {
            SheetIntent.CategoriesClicked -> updateState { copy(openSheet = SearchSheet.Categories) }

            is SheetIntent.CategoryToggled -> updateState { copy(filter = filter.toggling(intent.categoryId)) }

            SheetIntent.CategoriesCleared ->
                updateState { copy(filter = filter.copy(categoryIds = emptySet()), openSheet = null) }

            SheetIntent.CategoriesClosed -> updateState { copy(openSheet = null) }

            SheetIntent.AmountsClicked ->
                updateState { copy(openSheet = SearchSheet.Amounts(filter.toTypedAmountRange())) }

            is SheetIntent.SmallestAmountTyped -> typeAmounts { withSmallest(intent.text) }

            is SheetIntent.LargestAmountTyped -> typeAmounts { withLargest(intent.text) }

            SheetIntent.AmountsCleared ->
                updateState { copy(filter = filter.within(TypedAmountRange()), openSheet = null) }

            is SheetIntent.AmountsClosed -> closeAmounts(intent)
        }
    }

    private fun typeAmounts(edit: TypedAmountRange.() -> TypedAmountRange) {
        val sheet: SearchSheet.Amounts = currentState.openSheet as? SearchSheet.Amounts ?: return
        updateState { copy(openSheet = SearchSheet.Amounts(sheet.range.edit())) }
    }

    private fun closeAmounts(shown: SheetIntent.AmountsClosed) {
        val sheet: SearchSheet.Amounts = currentState.openSheet as? SearchSheet.Amounts ?: return
        val range: TypedAmountRange = sheet.range.withSmallest(shown.smallest).withLargest(shown.largest)
        updateState { copy(filter = filter.within(range), openSheet = null) }
    }

    private fun readAgainWhatFailed() {
        categoriesRead.restartIfStopped()
        if (resultsRead?.isActive == false) readResults(currentState.asked)
    }

    @OptIn(FlowPreview::class)
    private fun readResultsOnEachPause() {
        state
            .map { current: SearchUiState -> current.asked }
            .distinctUntilChanged()
            .onEach(::leavePreviousRead)
            .debounce { asked: TransactionFilter -> if (asked.query.isEmpty()) 0L else TYPING_PAUSE_MS }
            .onEach(::readResults)
            .launchIn(viewModelScope)
    }

    private fun leavePreviousRead(asked: TransactionFilter) {
        resultsRead?.cancel()
        if (asked.isEmpty) updateState { copy(lastResults = null, lastFailure = null) }
    }

    private fun readResults(asked: TransactionFilter) {
        resultsRead?.cancel()
        if (asked.isEmpty) return

        updateState { copy(lastFailure = lastFailure?.beingRetried(asked)) }
        resultsRead = combine(transactionSearchRepository.observe(asked), todayFlow()) {
                found: FoundTransactions,
                today: LocalDate,
            ->
            buildSearchResults(asked, found, today)
        }
            .onEach { results: SearchResults -> updateState { copy(lastResults = results, lastFailure = null) } }
            .launchSafeIn(
                onError = { _: DomainException ->
                    updateState {
                        copy(
                            lastResults = lastResults?.takeIf { results: SearchResults -> results.asked == asked },
                            lastFailure = FailedSearch(asked, ReadFailure()),
                        )
                    }
                    null
                },
            )
    }

    private fun readCategories(): Job {
        updateState {
            copy(categories = categories.beingRetried())
        }
        return getCategoryOrder.ordersByType(todayFlow())
            .onEach { orders: Map<CategoryType, CategoryOrder> ->
                val inPadOrder: List<Category> = orders.values.flatMap(CategoryOrder::categories)
                updateState { copy(categories = SearchCategories.Read(inPadOrder.map(Category::toSelectable))) }
            }
            .launchSafeIn(
                onError = { _: DomainException ->
                    updateState { copy(categories = categories.afterFailure()) }
                    null
                },
            )
    }
}

private fun SearchCategories.beingRetried(): SearchCategories = when (this) {
    is SearchCategories.Unreadable -> SearchCategories.Unreadable(ReadFailure(isRetrying = true))
    SearchCategories.Reading, is SearchCategories.Read -> this
}

private fun SearchCategories.afterFailure(): SearchCategories = when (this) {
    is SearchCategories.Read -> this
    SearchCategories.Reading, is SearchCategories.Unreadable -> SearchCategories.Unreadable(ReadFailure())
}

private fun FailedSearch.beingRetried(asked: TransactionFilter): FailedSearch? =
    takeIf { it.asked == asked }?.copy(failure = ReadFailure(isRetrying = true))

private fun TransactionFilter.toggling(categoryId: CategoryId): TransactionFilter =
    copy(categoryIds = if (categoryId in categoryIds) categoryIds - categoryId else categoryIds + categoryId)
