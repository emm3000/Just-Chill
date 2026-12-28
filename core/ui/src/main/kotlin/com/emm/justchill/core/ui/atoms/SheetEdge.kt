package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private val TallerThanAnyWindow: Dp = 4000.dp

@Composable
internal fun Modifier.sheetEdgeOverContent(handleHeight: () -> Int): Modifier {
    val color: Color = LocalEmmColors.current.border
    val shape: CornerBasedShape = LocalEmmRadii.current.rLTop
    val width: Dp = LocalEmmSpacing.current.hairline

    return drawWithContent {
        drawContent()
        translate(top = -handleHeight().toFloat()) { drawSheetEdge(color = color, shape = shape, width = width) }
    }
}

private fun DrawScope.drawSheetEdge(color: Color, shape: CornerBasedShape, width: Dp) {
    val stroke: Float = width.toPx()
    val edge = Size(width = size.width - stroke, height = TallerThanAnyWindow.toPx())

    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = edge,
        cornerRadius = CornerRadius(shape.topStart.toPx(size, this) - stroke / 2),
        style = Stroke(width = stroke),
    )
}
