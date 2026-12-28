package com.emm.justchill.feature.category.categories

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface CategoriesIntent : UiIntent {

    data class TypePicked(val type: CategoryType) : CategoriesIntent

    data object ScreenShown : CategoriesIntent

    data object RetryClicked : CategoriesIntent

    data object AddCategoryClicked : CategoriesIntent

    data class CategoryClicked(val categoryId: String) : CategoriesIntent
}
