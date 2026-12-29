package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.category.toSelectable

internal fun AddTransactionViewModel.press(keys: String) {
    keys.forEach { key: Char ->
        val pressed: KeypadKey = if (key == '.') KeypadKey.Point else KeypadKey.Digit(key.digitToInt())
        onIntent(AddTransactionIntent.OnKeyPressed(pressed))
    }
}

internal fun AddTransactionViewModel.tap(category: Category) {
    onIntent(AddTransactionIntent.OnCategoryPicked(category.toSelectable()))
}

internal fun AddTransactionViewModel.note(text: String) {
    onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Note))
    onIntent(AddTransactionIntent.OnNoteClosed(text))
}
