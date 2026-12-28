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

internal fun SemanticsNodeInteraction.drawnWidth(): Float = drawnRight() - drawnLeft()

internal fun SemanticsNodeInteraction.isUnderlined(): Boolean =
    textLayout().layoutInput.style.textDecoration == TextDecoration.Underline

internal fun SemanticsNodeInteraction.drawnLeft(): Float =
    fetchSemanticsNode().boundsInRoot.left + textLayout().getLineLeft(0)

internal fun SemanticsNodeInteraction.drawnRight(): Float =
    fetchSemanticsNode().boundsInRoot.left + textLayout().getLineRight(0)

private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
    val layouts: MutableList<TextLayoutResult> = mutableListOf()
    performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> val _: Boolean = read(layouts) }
    return layouts.single()
}
