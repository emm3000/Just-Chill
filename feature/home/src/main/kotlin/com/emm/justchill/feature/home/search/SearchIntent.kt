package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface SearchIntent : UiIntent {
    data object ScreenShown : SearchIntent
    data object RetryClicked : SearchIntent
    data class QueryChanged(val query: String) : SearchIntent
    data object FiltersCleared : SearchIntent

    sealed interface SheetIntent : SearchIntent {
        data object CategoriesClicked : SheetIntent
        data class CategoryToggled(val categoryId: CategoryId) : SheetIntent
        data object CategoriesCleared : SheetIntent
        data object CategoriesClosed : SheetIntent
        data object AmountsClicked : SheetIntent
        data class SmallestAmountTyped(val text: String) : SheetIntent
        data class LargestAmountTyped(val text: String) : SheetIntent
        data object AmountsCleared : SheetIntent
        data class AmountsClosed(val smallest: String, val largest: String) : SheetIntent
    }
}
