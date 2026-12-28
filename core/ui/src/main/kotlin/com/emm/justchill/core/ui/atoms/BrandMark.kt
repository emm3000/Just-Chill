package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

private val QuietDot: Dp = 55.5.dp

private const val STROKE: Float = 13f

private const val LINE_Y: Float = 69f

private const val BEND_START_X: Float = 56f

private const val BEND_CORNER_X: Float = 72f

private const val BEND_END_X: Float = 75.5f

private const val BEND_END_Y: Float = 54f

private const val DOT_X: Float = 82f

private const val DOT_Y: Float = 34f

private const val DOT_RADIUS: Float = 9.5f

private const val TOP: Float = DOT_Y - DOT_RADIUS

private const val HEIGHT: Float = LINE_Y + STROKE / 2 - TOP

private const val QUIET_END: Float = 0.85f

@Composable
fun BrandMark(
    color: Color,
    modifier: Modifier = Modifier,
    dotSize: Dp = QuietDot,
    endShareOfWidth: Float = QUIET_END,
) {
    val boardUnit: Dp = dotSize / (DOT_RADIUS * 2)

    Canvas(modifier = modifier.fillMaxWidth().height(boardUnit * HEIGHT).clipToBounds()) {
        val unit: Float = boardUnit.toPx()
        val boardStart: Float = size.width * endShareOfWidth / unit - (DOT_X + DOT_RADIUS)

        withTransform({
            scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero)
            translate(left = boardStart, top = -TOP)
        }) { drawBrandMark(color = color, lineStartX = -boardStart - STROKE) }
    }
}

private fun DrawScope.drawBrandMark(color: Color, lineStartX: Float) {
    val line: Path = Path().apply {
        moveTo(lineStartX, LINE_Y)
        lineTo(BEND_START_X, LINE_Y)
        quadraticTo(BEND_CORNER_X, LINE_Y, BEND_END_X, BEND_END_Y)
    }

    drawPath(path = line, color = color, style = Stroke(width = STROKE, cap = StrokeCap.Round))
    drawCircle(color = color, radius = DOT_RADIUS, center = Offset(DOT_X, DOT_Y))
}

@PreviewAtom
@Composable
private fun BrandMarkPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            BrandMark(color = LocalEmmColors.current.surface2)
        }
    }
}
