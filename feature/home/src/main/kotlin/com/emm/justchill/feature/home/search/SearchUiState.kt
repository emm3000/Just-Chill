package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.mvi.UiState

data class SearchUiState(
    val filter: TransactionFilter = TransactionFilter.None,
    val categories: SearchCategories = SearchCategories.Loading,
    val lastResults: SearchResults? = null,
    val lastFailedAsk: TransactionFilter? = null,
    val openSheet: SearchSheet? = null,
) : UiState {

    val asked: TransactionFilter
        get() = filter.copy(query = filter.query.trim(), categoryIds = liveCategoryIds)

    val chosenCategories: List<SelectableCategory>
        get() = (categories as? SearchCategories.Read)?.categories.orEmpty()
            .filter { category: SelectableCategory -> category.categoryId in filter.categoryIds }

    val page: SearchPage
        get() {
            val hasFailedRead: Boolean = lastFailedAsk == asked
            val results: SearchResults? = lastResults
            return when {
                asked.isEmpty -> SearchPage.NothingAsked
                hasFailedRead && results?.asked != asked -> SearchPage.Unreadable
                results == null -> SearchPage.Loading
                results.months.isEmpty() -> nothingFoundPage(results.asked, categoriesOf(results.asked), hasFailedRead)
                else -> SearchPage.Found(results, hasFailedRead)
            }
        }

    private val liveCategoryIds: Set<CategoryId>
        get() = when (categories) {
            is SearchCategories.Read -> filter.categoryIds.intersect(categories.ids)
            SearchCategories.Loading, SearchCategories.Unreadable -> filter.categoryIds
        }

    private fun categoriesOf(asked: TransactionFilter): List<SelectableCategory> =
        (categories as? SearchCategories.Read)?.categories.orEmpty()
            .filter { category: SelectableCategory -> category.categoryId in asked.categoryIds }
}
