package com.emm.justchill.core.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

internal fun SemanticsNodeInteraction.colorAt(x: Dp, y: Dp): Color {
    val density: Density = density()
    return pixels()[with(density) { x.roundToPx() }, with(density) { y.roundToPx() }]
}

internal fun SemanticsNodeInteraction.cornersOfItsLines(text: SemanticsNodeInteraction): List<Color> {
    val pixels: PixelMap = pixels()
    val origin: Offset = text.fetchSemanticsNode().positionInRoot - fetchSemanticsNode().positionInRoot
    val layout: TextLayoutResult = text.textLayout()
    return (0 until layout.lineCount).flatMap { line: Int ->
        val columns: List<Float> = listOf(layout.getLineLeft(line) - 1, layout.getLineRight(line) + 1)
        val rows: List<Float> = listOf(layout.getLineTop(line) + 1, layout.getLineBottom(line) - 1)
        columns.flatMap { x: Float ->
            rows.map { y: Float -> pixels[(origin.x + x).roundToInt(), (origin.y + y).roundToInt()] }
        }
    }
}

internal fun SemanticsNodeInteraction.colorsDownTheMiddle(): List<Color> {
    val pixels: PixelMap = pixels()
    return (0 until pixels.height).map { y: Int -> pixels[pixels.width / 2, y] }
}

internal fun SemanticsNodeInteraction.hasPixelOf(color: Color): Boolean {
    val pixels: PixelMap = pixels()
    return (0 until pixels.height).any { y: Int -> (0 until pixels.width).any { x: Int -> pixels[x, y] == color } }
}

internal fun SemanticsNodeInteraction.hasPixelOtherThan(color: Color, x: ClosedRange<Dp>, y: ClosedRange<Dp>): Boolean {
    val pixels: PixelMap = pixels()
    val density: Density = density()
    val columns: IntRange = with(density) { x.start.roundToPx()..x.endInclusive.roundToPx() }
    val rows: IntRange = with(density) { y.start.roundToPx()..y.endInclusive.roundToPx() }
    return rows.any { row: Int -> columns.any { column: Int -> pixels[column, row] != color } }
}

private fun SemanticsNodeInteraction.pixels(): PixelMap = captureToImage().toPixelMap()

private fun SemanticsNodeInteraction.density(): Density {
    val node: SemanticsNode = fetchSemanticsNode()
    return node.layoutInfo.density
}
