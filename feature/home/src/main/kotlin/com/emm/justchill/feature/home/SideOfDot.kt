package com.emm.justchill.feature.home

import kotlin.math.abs

internal data class SideOfDot(val isBeforeDot: Boolean, val nearestX: Float, val room: Float)

internal fun widerSideOfDot(dotX: Float, chartWidth: Float, gap: Float, margin: Float): SideOfDot {
    val isBeforeDot: Boolean = dotX >= chartWidth / 2
    val nearestX: Float = if (isBeforeDot) dotX - gap else dotX + gap
    val columnEdge: Float = if (isBeforeDot) margin else chartWidth - margin
    return SideOfDot(isBeforeDot = isBeforeDot, nearestX = nearestX, room = abs(columnEdge - nearestX))
}
