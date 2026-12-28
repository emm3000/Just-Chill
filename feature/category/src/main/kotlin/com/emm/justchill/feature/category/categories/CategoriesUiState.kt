package com.emm.justchill.feature.category.categories

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.category.FailedRead

data class CategoriesUiState(
    val shownType: CategoryType = CategoryType.Spend,
    val counted: CountedCategories? = null,
    val failedRead: FailedRead? = null,
) : UiState {

    val page: CategoriesPageUi = pageOf(rows = counted?.rowsOf(shownType))

    private fun pageOf(rows: List<CategoryRowUi>?): CategoriesPageUi = when {
        rows.isNullOrEmpty() && failedRead != null -> {
            CategoriesPageUi.Unreadable(isRetrying = failedRead == FailedRead.Retrying)
        }

        rows == null -> CategoriesPageUi.Loading

        rows.isEmpty() -> CategoriesPageUi.Empty(counted?.uncategorizedCountOf(shownType))

        else -> CategoriesPageUi.Rows(rows, counted?.uncategorizedCountOf(shownType), failedRead)
    }
}
