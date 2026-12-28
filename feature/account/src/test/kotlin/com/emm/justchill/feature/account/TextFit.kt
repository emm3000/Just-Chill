package com.emm.justchill.feature.account

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal fun ComposeContentTestRule.assertEveryTextIsWhole(screen: String) {
    val layouts: List<TextLayoutResult> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { node: SemanticsNode -> node.textLayout() }

    assertTrue(layouts.isNotEmpty(), "$screen draws no text, so this proves nothing")
    val badlyDrawn: List<String> = layouts
        .filter { layout: TextLayoutResult -> layout.isCut() || layout.hasBrokenWord() }
        .map { layout: TextLayoutResult -> layout.layoutInput.text.text }
    assertEquals(emptyList(), badlyDrawn, screen)
}

private fun SemanticsNode.textLayout(): TextLayoutResult {
    val layouts: MutableList<TextLayoutResult> = mutableListOf()
    val _: Boolean? = config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
    return layouts.single()
}

private fun TextLayoutResult.isCut(): Boolean {
    val isNarrowed: Boolean = lineCount == 1 && multiParagraph.maxIntrinsicWidth > size.width
    return isNarrowed || didOverflowHeight || isLineEllipsized(lineCount - 1)
}

private fun TextLayoutResult.hasBrokenWord(): Boolean {
    val text: String = layoutInput.text.text
    return (0 until lineCount - 1).any { line: Int -> !text[getLineEnd(line) - 1].isWhitespace() }
}
