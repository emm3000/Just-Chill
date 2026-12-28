package com.emm.justchill.feature.home

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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

internal fun ComposeContentTestRule.assertShownWithNoTextCut(expected: String) {
    val texts: SemanticsNodeInteractionCollection =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
    val shown: List<String> = texts.fetchSemanticsNodes().map { node: SemanticsNode ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(separator = "")
    }

    assertTrue(expected in shown, "$expected of $shown")
    shown.forEachIndexed { index: Int, text: String ->
        assertFalse(texts[index].isTextCut() || texts[index].isWordBroken(), text)
    }
}
