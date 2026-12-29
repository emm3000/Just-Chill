package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.presentation.category.toSelectable
import kotlin.test.assertIs

internal val EditTransactionViewModel.editing: EditTransactionPage.Editing
    get() = assertIs<EditTransactionPage.Editing>(state.value.page)

internal fun EditTransactionViewModel.pick(category: Category) {
    onIntent(EditTransactionIntent.CategoryPicked(category.toSelectable()))
}

internal fun EditTransactionViewModel.note(text: String) {
    onIntent(EditTransactionIntent.SheetRequested(EditTransactionSheet.Note))
    onIntent(EditTransactionIntent.NoteClosed(text))
}
