package com.emm.justchill.feature.category

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult

internal fun ComposeContentTestRule.brokenTexts(): List<String> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { node: SemanticsNode -> node.textLayout() }
        .filter { layout: TextLayoutResult -> layout.isBroken() }
        .map { layout: TextLayoutResult -> layout.words() }

private fun SemanticsNode.textLayout(): TextLayoutResult {
    val layouts: MutableList<TextLayoutResult> = mutableListOf()
    val _: Boolean? = config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
    return layouts.single()
}

private fun TextLayoutResult.words(): String = layoutInput.text.text

private fun TextLayoutResult.isBroken(): Boolean = isCut() || isBrokenInAWord()

private fun TextLayoutResult.isCut(): Boolean {
    val isNarrowed: Boolean = lineCount == 1 && multiParagraph.maxIntrinsicWidth > size.width
    return isNarrowed || didOverflowHeight || isLineEllipsized(lineCount - 1)
}

private fun TextLayoutResult.isBrokenInAWord(): Boolean =
    (0 until lineCount - 1).any { line: Int -> !words()[getLineEnd(line) - 1].isWhitespace() }
