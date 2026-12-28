package com.emm.justchill.feature.home.components

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.feature.home.ChartFrame

internal val LineThickness: Dp = 8.dp

internal val ReferenceThickness: Dp = 3.dp

internal val DotRadius: Dp = 10.dp

internal val LimitThickness: Dp = 2.dp

internal val LimitDotLength: Dp = 4.dp

internal val LimitDotSpacing: Dp = 6.dp

internal val GapOverTheLimit: Dp = 5.dp

private val GapBeforeDot: Dp = 21.dp

private val RoomOverTheLine: Dp = 24.dp

private val RoomUnderTheLine: Dp = 12.dp

private val RoomAfterTheLastDay: Dp = 20.dp

internal fun Density.monthLineFrame(width: Float, height: Float, limitNameHeight: Float): ChartFrame = ChartFrame(
    width = width,
    height = height,
    topInset = maxOf(RoomOverTheLine.toPx(), limitNameHeight + GapOverTheLimit.toPx()),
    bottomInset = RoomUnderTheLine.toPx(),
    endInset = RoomAfterTheLastDay.toPx(),
    gapBeforeDot = GapBeforeDot.toPx(),
)
