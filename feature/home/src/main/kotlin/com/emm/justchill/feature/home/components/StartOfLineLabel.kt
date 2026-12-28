package com.emm.justchill.feature.home.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.ChartPoint
import com.emm.justchill.feature.home.MonthAnswer
import com.emm.justchill.feature.home.SideOfDot
import com.emm.justchill.feature.home.monthLineShape
import com.emm.justchill.feature.home.widerSideOfDot
import kotlin.math.roundToInt

private val SpaceBesideDot: Dp = 14.dp

@Composable
internal fun StartOfLineLabel(answer: MonthAnswer, lineHeight: Dp, modifier: Modifier = Modifier) {
    Text(
        text = "Tu línea empieza aquí",
        style = LocalEmmType.current.labelL,
        color = LocalEmmColors.current.textPrimary,
        modifier = modifier.besideDotOf(answer, lineHeight = lineHeight, margin = LocalEmmSpacing.current.s5),
    )
}

private fun Modifier.besideDotOf(answer: MonthAnswer, lineHeight: Dp, margin: Dp): Modifier =
    layout { measurable, constraints ->
        val width: Int = constraints.maxWidth
        val height: Int = lineHeight.roundToPx()
        val dot: ChartPoint = monthLineShape(answer, monthLineFrame(width.toFloat(), height.toFloat())).today
        val side: SideOfDot = widerSideOfDot(
            dotX = dot.x,
            chartWidth = width.toFloat(),
            gap = (DotRadius + SpaceBesideDot).toPx(),
            margin = margin.toPx(),
        )
        val label: Placeable = measurable.measure(Constraints(maxWidth = side.room.toInt(), maxHeight = height))
        val x: Float = if (side.isBeforeDot) side.nearestX - label.width else side.nearestX
        val y: Float = (dot.y - label.height / 2f).coerceIn(0f, (height - label.height).toFloat())

        layout(width, height) { label.place(x.roundToInt(), y.roundToInt()) }
    }
