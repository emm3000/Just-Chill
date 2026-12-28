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
import com.emm.justchill.feature.home.ChartFrame
import com.emm.justchill.feature.home.MonthLineShape
import com.emm.justchill.feature.home.SideOfDot
import com.emm.justchill.feature.home.topOfStartLabel
import com.emm.justchill.feature.home.widerSideOfDot
import kotlin.math.roundToInt

private val SpaceBesideDot: Dp = 14.dp

@Composable
internal fun StartOfLineLabel(shape: MonthLineShape, frame: ChartFrame, modifier: Modifier = Modifier) {
    Text(
        text = "Tu línea empieza aquí",
        style = LocalEmmType.current.labelL,
        color = LocalEmmColors.current.textPrimary,
        modifier = modifier.besideDotOf(shape, frame = frame, margin = LocalEmmSpacing.current.s5),
    )
}

private fun Modifier.besideDotOf(shape: MonthLineShape, frame: ChartFrame, margin: Dp): Modifier =
    layout { measurable, _ ->
        val height: Int = frame.height.roundToInt()
        val side: SideOfDot = widerSideOfDot(
            dotX = shape.dot.x,
            chartWidth = frame.width,
            gap = (DotRadius + SpaceBesideDot).toPx(),
            margin = margin.toPx(),
        )
        val label: Placeable = measurable.measure(Constraints(maxWidth = side.room.toInt(), maxHeight = height))
        val x: Float = if (side.isBeforeDot) side.nearestX - label.width else side.nearestX
        val y: Float = topOfStartLabel(
            dotY = shape.dot.y,
            labelHeight = label.height.toFloat(),
            limitY = shape.limit?.y,
            frame = frame,
            gap = LimitThickness.toPx(),
        )
        layout(frame.width.roundToInt(), height) { label.place(x.roundToInt(), y.roundToInt()) }
    }
