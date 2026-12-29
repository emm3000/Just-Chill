package com.emm.justchill.feature.category.addcategory

import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.feature.category.form.CategoryFormChange

sealed interface AddCategoryIntent : UiIntent {

    data class FormChanged(val change: CategoryFormChange) : AddCategoryIntent

    data class SaveClicked(val name: String) : AddCategoryIntent

    data class BackClicked(val name: String) : AddCategoryIntent

    data object LeaveConfirmed : AddCategoryIntent

    data object LeaveDismissed : AddCategoryIntent
}
