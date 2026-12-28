package com.emm.justchill.feature.category.editcategory

import com.emm.justchill.feature.category.form.CategoryFormUi

sealed interface EditCategoryPage {

    data object Loading : EditCategoryPage

    data class Unreadable(val isRetrying: Boolean) : EditCategoryPage

    data object Gone : EditCategoryPage

    data class Editing(val form: CategoryFormUi, val movementCount: Int?, val sheet: EditCategorySheet? = null) :
        EditCategoryPage {

        val isDeleting: Boolean get() = (sheet as? EditCategorySheet.Delete)?.attempt?.isRunning == true
    }
}
