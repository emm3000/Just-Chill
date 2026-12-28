package com.emm.justchill.feature.report

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult

internal fun ComposeContentTestRule.everyDrawnText(): List<TextLayoutResult> {
    val texts: SemanticsNodeInteractionCollection =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
    return List(texts.fetchSemanticsNodes().size) { index: Int -> texts[index].textLayout() }
}

internal val TextLayoutResult.words: String
    get() = layoutInput.text.text

internal fun TextLayoutResult.isCut(): Boolean {
    val isNarrowed: Boolean = lineCount == 1 && multiParagraph.maxIntrinsicWidth > size.width + 1
    val isLineTooWide: Boolean =
        (0 until lineCount).any { line: Int -> getLineRight(line) - getLineLeft(line) > size.width + 1 }
    return isNarrowed || isLineTooWide || didOverflowHeight || isLineEllipsized(lineCount - 1)
}

internal fun TextLayoutResult.isWordBroken(): Boolean =
    (0 until lineCount - 1).any { line: Int -> !words[getLineEnd(line) - 1].isWhitespace() }

private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
    val layouts: MutableList<TextLayoutResult> = mutableListOf()
    performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> val _: Boolean = read(layouts) }
    return layouts.single()
}
