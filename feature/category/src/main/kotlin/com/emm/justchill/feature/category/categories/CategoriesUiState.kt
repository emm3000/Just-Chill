package com.emm.justchill.feature.category.categories

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.presentation.mvi.UiState

data class CategoriesUiState(
    val shownType: CategoryType = CategoryType.Spend,
    val counted: CountedCategories? = null,
    val hasFailedRead: Boolean = false,
) : UiState {

    val page: CategoriesPageUi = pageOf(rows = counted?.rowsOf(shownType))

    private fun pageOf(rows: List<CategoryRowUi>?): CategoriesPageUi = when {
        rows.isNullOrEmpty() && hasFailedRead -> CategoriesPageUi.Unreadable
        rows == null -> CategoriesPageUi.Loading
        rows.isEmpty() -> CategoriesPageUi.Empty(counted?.uncategorizedCountOf(shownType))
        else -> CategoriesPageUi.Rows(rows, counted?.uncategorizedCountOf(shownType), hasFailedRead)
    }
}
