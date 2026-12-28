package com.emm.justchill.core.ui.atoms

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val FocusRingStroke: Dp = 3.dp

private val RingGap: Dp = 2.dp

internal fun Modifier.pillFocusRing(isFocused: Boolean, color: Color, corner: Dp): Modifier = drawBehind {
    if (isFocused) drawRingAround(color, corner)
}

private fun DrawScope.drawRingAround(color: Color, corner: Dp) {
    val stroke: Float = FocusRingStroke.toPx()
    val outset: Float = RingGap.toPx() + stroke / 2
    val ring = Size(width = size.width + 2 * outset, height = size.height + 2 * outset)

    drawRoundRect(
        color = color,
        topLeft = Offset(-outset, -outset),
        size = ring,
        cornerRadius = CornerRadius(corner.toPx() + outset),
        style = Stroke(width = stroke),
    )
}
