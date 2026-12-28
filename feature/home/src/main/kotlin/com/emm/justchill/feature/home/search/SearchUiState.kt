package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.home.ReadFailure

data class SearchUiState(
    val filter: TransactionFilter = TransactionFilter.None,
    val categories: SearchCategories = SearchCategories.Reading,
    val lastResults: SearchResults? = null,
    val lastFailure: FailedSearch? = null,
    val openSheet: SearchSheet? = null,
) : UiState {

    val asked: TransactionFilter
        get() = filter.copy(query = filter.query.trim(), categoryIds = liveCategoryIds)

    val chosenCategories: List<SelectableCategory>
        get() = (categories as? SearchCategories.Read)?.categories.orEmpty()
            .filter { category: SelectableCategory -> category.categoryId in filter.categoryIds }

    val page: SearchPage
        get() {
            val failure: ReadFailure? = lastFailure?.takeIf { failed: FailedSearch -> failed.asked == asked }?.failure
            val results: SearchResults? = lastResults
            return when {
                asked.isEmpty -> SearchPage.NothingAsked
                failure != null && results?.asked != asked -> SearchPage.Unreadable(failure)
                results == null -> SearchPage.Reading
                results.months.isEmpty() -> nothingFoundPage(results.asked, categoriesOf(results.asked), failure)
                else -> SearchPage.Found(results, failure)
            }
        }

    private val liveCategoryIds: Set<CategoryId>
        get() = when (categories) {
            is SearchCategories.Read -> filter.categoryIds.intersect(categories.ids)
            SearchCategories.Reading, is SearchCategories.Unreadable -> filter.categoryIds
        }

    private fun categoriesOf(asked: TransactionFilter): List<SelectableCategory> =
        (categories as? SearchCategories.Read)?.categories.orEmpty()
            .filter { category: SelectableCategory -> category.categoryId in asked.categoryIds }
}
