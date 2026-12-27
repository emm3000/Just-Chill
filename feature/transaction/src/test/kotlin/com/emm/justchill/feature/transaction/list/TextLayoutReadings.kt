package com.emm.justchill.feature.transaction.list

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration

internal fun SemanticsNodeInteraction.isTextCut(): Boolean {
    val layout: TextLayoutResult = textLayout()
    val isNarrowed: Boolean = layout.lineCount == 1 && layout.multiParagraph.maxIntrinsicWidth > layout.size.width
    return isNarrowed || layout.didOverflowHeight || layout.isLineEllipsized(layout.lineCount - 1)
}

internal fun SemanticsNodeInteraction.drawnFontSize(): Float = textLayout().layoutInput.style.fontSize.value

internal fun SemanticsNodeInteraction.isUnderlined(): Boolean =
    textLayout().layoutInput.style.textDecoration == TextDecoration.Underline

private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
    val layouts: MutableList<TextLayoutResult> = mutableListOf()
    performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> read(layouts) }
    return layouts.single()
}
