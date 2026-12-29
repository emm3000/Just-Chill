package com.emm.justchill.feature.category.editcategory

import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.feature.category.form.CategoryFormChange

sealed interface EditCategoryIntent : UiIntent {

    data class FormChanged(val change: CategoryFormChange) : EditCategoryIntent

    data class SaveClicked(val name: String) : EditCategoryIntent

    data object RetryClicked : EditCategoryIntent

    sealed interface ExitIntent : EditCategoryIntent

    data object BackClicked : ExitIntent

    data class FormBackClicked(val name: String) : ExitIntent

    data object LeaveConfirmed : ExitIntent

    data object DeleteClicked : ExitIntent

    data object DeleteConfirmed : ExitIntent

    data object SheetDismissed : ExitIntent
}
