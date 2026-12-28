package com.emm.justchill.feature.category.categories

import com.emm.justchill.feature.category.FailedRead

sealed interface CategoriesPageUi {

    data object Loading : CategoriesPageUi

    data class Unreadable(val isRetrying: Boolean) : CategoriesPageUi

    data class Empty(val uncategorizedCount: String?) : CategoriesPageUi

    data class Rows(val rows: List<CategoryRowUi>, val uncategorizedCount: String?, val failedRead: FailedRead?) :
        CategoriesPageUi
}
