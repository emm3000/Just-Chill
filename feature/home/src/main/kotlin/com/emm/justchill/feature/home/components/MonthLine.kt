package com.emm.justchill.feature.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.home.ChartPoint
import com.emm.justchill.feature.home.LineReference
import com.emm.justchill.feature.home.MonthAnswer
import com.emm.justchill.feature.home.MonthLineShape
import com.emm.justchill.feature.home.monthLineShape
import com.emm.justchill.feature.home.spokenLine

@Composable
internal fun MonthLine(answer: MonthAnswer, lineHeight: Dp, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val ink: Color = if (answer.isClosed) colors.textPrimary else colors.accentInk
    val spoken: String = answer.spokenLine()

    Column(modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }) {
        Box {
            Canvas(modifier = Modifier.fillMaxWidth().height(lineHeight)) {
                drawMonthLine(
                    shape = monthLineShape(answer, monthLineFrame(size.width, size.height)),
                    ink = ink,
                    ground = if (answer.isClosed) Color.Transparent else colors.accentArea,
                    referenceInk = colors.borderFocus,
                )
            }
            if (answer.reference == LineReference.FirstDayOfLedger) {
                StartOfLineLabel(answer = answer, lineHeight = lineHeight)
            }
        }
        MonthAxis(month = answer.month, reference = answer.reference)
    }
}

private fun DrawScope.drawMonthLine(shape: MonthLineShape, ink: Color, ground: Color, referenceInk: Color) {
    drawPath(path = shape.ground.closedUnder(LineThickness.toPx() / 2), color = ground)
    drawLine(points = shape.monthBefore, color = referenceInk, thickness = ReferenceThickness)
    drawLine(points = shape.line, color = ink, thickness = LineThickness)
    drawCircle(color = ink, radius = DotRadius.toPx(), center = shape.dot.toOffset())
}

private fun DrawScope.drawLine(points: List<ChartPoint>, color: Color, thickness: Dp) {
    drawPath(
        path = points.toPath(),
        color = color,
        style = Stroke(width = thickness.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun List<ChartPoint>.closedUnder(depth: Float): Path = toPath().apply {
    if (this@closedUnder.isEmpty()) return@apply
    val bottom: Float = first().y + depth
    lineTo(last().x, bottom)
    lineTo(first().x, bottom)
    close()
}

private fun List<ChartPoint>.toPath(): Path = Path().also { path: Path ->
    forEachIndexed { index: Int, point: ChartPoint ->
        if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
}

private fun ChartPoint.toOffset(): Offset = Offset(x, y)
