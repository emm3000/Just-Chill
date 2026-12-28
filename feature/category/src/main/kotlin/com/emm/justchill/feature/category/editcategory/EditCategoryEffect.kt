package com.emm.justchill.feature.category.editcategory

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface EditCategoryEffect : UiEffect {

    data object CategorySaved : EditCategoryEffect

    data class CategoryDeleted(val name: String) : EditCategoryEffect

    data object NavigateBack : EditCategoryEffect
}
