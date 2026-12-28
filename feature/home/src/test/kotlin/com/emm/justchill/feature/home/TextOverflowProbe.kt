package com.emm.justchill.feature.home

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult

internal fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
    val layouts: MutableList<TextLayoutResult> = mutableListOf()
    performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> val _: Boolean = read(layouts) }
    return layouts.single()
}

internal fun SemanticsNodeInteraction.isTextCut(): Boolean {
    val layout: TextLayoutResult = textLayout()
    val isNarrowed: Boolean = layout.lineCount == 1 && layout.multiParagraph.maxIntrinsicWidth > layout.size.width
    return isNarrowed || layout.didOverflowHeight || layout.isLineEllipsized(layout.lineCount - 1)
}

internal fun SemanticsNodeInteraction.isWordBroken(): Boolean {
    val layout: TextLayoutResult = textLayout()
    val text: String = layout.layoutInput.text.text
    return (0 until layout.lineCount - 1).any { line: Int -> !text[layout.getLineEnd(line) - 1].isWhitespace() }
}
