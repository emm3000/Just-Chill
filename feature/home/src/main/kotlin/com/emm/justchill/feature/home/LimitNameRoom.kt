package com.emm.justchill.feature.home

internal data class NameCorner(val end: Float, val bottom: Float)

internal fun MonthLineShape.isClearOf(name: NameCorner, dotRadius: Float, lineRadius: Float): Boolean {
    val isLineClear: Boolean = (line + lineOverLimit).none { point: ChartPoint -> name.touches(point, lineRadius) }
    return isLineClear && !name.touches(dot, dotRadius)
}

private fun NameCorner.touches(point: ChartPoint, radius: Float): Boolean =
    point.x - radius < end && point.y - radius < bottom
