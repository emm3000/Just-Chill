package com.emm.justchill.feature.loan.loans

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult

internal fun SemanticsNode.textLayout(): TextLayoutResult {
    val layouts: MutableList<TextLayoutResult> = mutableListOf()
    val _: Boolean? = config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
    return layouts.single()
}

internal fun TextLayoutResult.words(): String = layoutInput.text.text

internal fun TextLayoutResult.isBroken(): Boolean = isCut() || isBrokenInAWord()

private fun TextLayoutResult.isCut(): Boolean {
    val isNarrowed: Boolean = lineCount == 1 && multiParagraph.maxIntrinsicWidth > size.width
    return isNarrowed || didOverflowHeight || isLineEllipsized(lineCount - 1)
}

private fun TextLayoutResult.isBrokenInAWord(): Boolean =
    (0 until lineCount - 1).any { line: Int -> !words()[getLineEnd(line) - 1].isWhitespace() }
