package com.emm.justchill.feature.category.editcategory

import com.emm.justchill.core.presentation.mvi.UiState

data class EditCategoryUiState(val page: EditCategoryPage = EditCategoryPage.Loading) : UiState
