package com.emm.justchill.feature.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.home.ChartFrame
import com.emm.justchill.feature.home.ChartPoint
import com.emm.justchill.feature.home.LimitMark
import com.emm.justchill.feature.home.MonthAnswer
import com.emm.justchill.feature.home.MonthLineShape
import com.emm.justchill.feature.home.monthLineShape
import com.emm.justchill.feature.home.nameOnTheLine
import com.emm.justchill.feature.home.spokenLine

@Composable
internal fun MonthLine(answer: MonthAnswer, lineHeight: Dp, modifier: Modifier = Modifier) {
    val spoken: String = answer.spokenLine()
    val limitName: String? = answer.limit?.nameOnTheLine()
    val nameSize: IntSize = limitNameSize(limitName)

    BoxWithConstraints(modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }) {
        val density: Density = LocalDensity.current
        val frame: ChartFrame = with(density) {
            monthLineFrame(constraints.maxWidth.toFloat(), lineHeight.toPx(), nameSize.height.toFloat())
        }
        val shape: MonthLineShape = monthLineShape(answer, frame)
        val margin: Dp = LocalEmmSpacing.current.s5
        val limitUnderName: LimitMark? =
            with(density) { limitWithRoomForItsName(shape, nameSize, margin, answer.isFirstDayOfLedger) }
        Column {
            Box {
                MonthDrawing(answer = answer, shape = shape, lineHeight = lineHeight)
                if (answer.isFirstDayOfLedger) StartOfLineLabel(shape = shape, frame = frame)
                if (limitName != null && limitUnderName != null) {
                    LimitName(name = limitName, size = nameSize, limit = limitUnderName, margin = margin)
                }
            }
            MonthAxis(
                month = answer.month,
                reference = answer.reference,
                limitName = limitName.takeIf { limitUnderName == null },
            )
        }
    }
}

@Composable
private fun MonthDrawing(answer: MonthAnswer, shape: MonthLineShape, lineHeight: Dp) {
    val colors: EmmColors = LocalEmmColors.current
    val ink: Color = if (answer.isClosed) colors.textPrimary else colors.accentInk
    val isOverLimit: Boolean = answer.limitStillRunning?.isOver == true
    val inks = MonthLineInks(
        line = ink,
        ground = if (answer.isClosed) Color.Transparent else colors.accentArea,
        monthBefore = colors.borderFocus,
        limit = colors.textSecondary,
        overLimit = colors.warning,
        dot = if (isOverLimit) colors.warning else ink,
    )

    Canvas(modifier = Modifier.fillMaxWidth().height(lineHeight)) { drawMonthLine(shape, inks) }
}

private fun DrawScope.drawMonthLine(shape: MonthLineShape, inks: MonthLineInks) {
    drawPath(path = shape.ground.closedUnder(LineThickness.toPx() / 2), color = inks.ground)
    drawLine(points = shape.monthBefore, color = inks.monthBefore, thickness = ReferenceThickness)
    if (shape.limit != null) drawLimit(y = shape.limit.y, color = inks.limit)
    drawLine(points = shape.line, color = inks.line, thickness = LineThickness)
    drawLine(points = shape.lineOverLimit, color = inks.overLimit, thickness = LineThickness)
    drawCircle(color = inks.dot, radius = DotRadius.toPx(), center = shape.dot.toOffset())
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
