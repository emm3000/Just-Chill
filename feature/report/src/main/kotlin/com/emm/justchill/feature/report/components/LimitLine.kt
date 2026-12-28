package com.emm.justchill.feature.report.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun Modifier.limitAcrossColumns(bars: List<MonthBar>, plotHeight: Dp, columnGap: Dp): Modifier {
    val runs: List<LimitRun> = limitRuns(bars)
    val drawLine: DrawScope.(Offset, Offset) -> Unit = limitLine()

    return drawWithContent {
        drawContent()
        val columnAndGap: Float = (size.width + columnGap.toPx()) / bars.size
        runs.forEach { run: LimitRun ->
            val y: Float = plotHeight.toPx() * (1f - run.fraction)
            drawLine(
                Offset(x = columnAndGap * run.firstBar, y = y),
                Offset(x = columnAndGap * (run.lastBar + 1) - columnGap.toPx(), y = y),
            )
        }
    }
}

@Composable
internal fun Modifier.limitAcrossRow(limitFraction: Float?): Modifier {
    val drawLine: DrawScope.(Offset, Offset) -> Unit = limitLine()
    val overhang: Dp = LocalEmmSpacing.current.hairline * 2

    return drawWithContent {
        drawContent()
        if (limitFraction == null) return@drawWithContent
        val x: Float = size.width * limitFraction - overhang.toPx() / 2
        drawLine(Offset(x = x, y = -overhang.toPx()), Offset(x = x, y = size.height + overhang.toPx()))
    }
}

@Composable
private fun limitLine(): DrawScope.(Offset, Offset) -> Unit {
    val colors: EmmColors = LocalEmmColors.current
    val dot: Dp = LocalEmmSpacing.current.hairline * 2

    return { start: Offset, end: Offset ->
        val dots: PathEffect = PathEffect.dashPathEffect(floatArrayOf(dot.toPx(), dot.toPx()))
        drawLine(color = colors.bg, start = start, end = end, strokeWidth = dot.toPx() * 3)
        drawLine(color = colors.textSecondary, start = start, end = end, strokeWidth = dot.toPx(), pathEffect = dots)
    }
}
