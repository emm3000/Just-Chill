package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

internal data class WholeWordsAutoSize(private val smallest: TextUnit, private val largest: TextUnit) : TextAutoSize {

    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit =
        generateSequence(largest.value) { size: Float -> size - 1 }
            .takeWhile { size: Float -> size > smallest.value }
            .map { size: Float -> size.sp }
            .firstOrNull { size: TextUnit -> performLayout(constraints, text, size).hasWholeWords() }
            ?: smallest
}

private fun TextLayoutResult.hasWholeWords(): Boolean {
    val text: String = layoutInput.text.text
    val isBrokenInAWord: Boolean =
        (0 until lineCount - 1).any { line: Int -> !text[getLineEnd(line) - 1].isWhitespace() }
    return !isBrokenInAWord && !isLineEllipsized(lineCount - 1)
}
