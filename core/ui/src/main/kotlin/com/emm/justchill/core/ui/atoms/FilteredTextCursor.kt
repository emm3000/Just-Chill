package com.emm.justchill.core.ui.atoms

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

fun TextFieldValue.rewrittenTo(filtered: String): TextFieldValue {
    // The same value keeps the IME composition; a rebuilt one drops it.
    if (text == filtered) return this
    val start = cursorAfterFiltering(text, selection.start, filtered)
    val end = cursorAfterFiltering(text, selection.end, filtered)
    return TextFieldValue(text = filtered, selection = TextRange(start, end))
}

internal fun cursorAfterFiltering(typed: String, cursor: Int, filtered: String): Int {
    var kept = 0
    var mapped = 0
    for (index in typed.indices) {
        if (index == cursor) mapped = kept
        if (kept < filtered.length && typed[index] == filtered[kept]) kept++
    }
    if (cursor >= typed.length) mapped = kept
    return if (kept == filtered.length) mapped else filtered.length
}
