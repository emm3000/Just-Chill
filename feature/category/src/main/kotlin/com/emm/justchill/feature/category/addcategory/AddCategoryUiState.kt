package com.emm.justchill.feature.category.addcategory

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.category.form.CategoryFormUi

data class AddCategoryUiState(
    val categoryType: CategoryType,
    val form: CategoryFormUi,
    val isLeaveAsked: Boolean = false,
) : UiState
