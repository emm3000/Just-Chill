package com.emm.justchill.feature.category.addcategory

import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.feature.category.form.CategoryFormChange

sealed interface AddCategoryIntent : UiIntent {

    data class FormChanged(val change: CategoryFormChange) : AddCategoryIntent

    data object SaveClicked : AddCategoryIntent

    data object BackClicked : AddCategoryIntent

    data object LeaveConfirmed : AddCategoryIntent

    data object LeaveDismissed : AddCategoryIntent
}
