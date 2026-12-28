package com.emm.justchill.feature.category.categories

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface CategoriesEffect : UiEffect {

    data class NavigateToAddCategory(val type: CategoryType) : CategoriesEffect

    data class NavigateToCategory(val categoryId: String) : CategoriesEffect
}
