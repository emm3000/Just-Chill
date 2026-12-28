package com.emm.justchill.feature.category.addcategory

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface AddCategoryEffect : UiEffect {

    data class CategorySaved(val created: Category) : AddCategoryEffect

    data object NavigateBack : AddCategoryEffect
}
