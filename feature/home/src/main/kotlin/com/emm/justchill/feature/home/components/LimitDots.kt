package com.emm.justchill.feature.home.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope

internal fun DrawScope.drawLimit(y: Float, color: Color) {
    drawLine(
        color = color,
        start = Offset(x = 0f, y = y),
        end = Offset(x = size.width, y = y),
        strokeWidth = LimitThickness.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(LimitDotLength.toPx(), LimitDotSpacing.toPx())),
    )
}
