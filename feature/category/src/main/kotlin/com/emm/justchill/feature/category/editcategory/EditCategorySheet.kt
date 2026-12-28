package com.emm.justchill.feature.category.editcategory

import com.emm.justchill.feature.category.form.WriteAttempt

sealed interface EditCategorySheet {

    data object LeaveUnsaved : EditCategorySheet

    data class Delete(val attempt: WriteAttempt = WriteAttempt()) : EditCategorySheet
}
