package com.emm.justchill.feature.home

internal data class LineCrossing(val under: List<ChartPoint>, val over: List<ChartPoint>)

internal fun List<ChartPoint>.crossing(limitY: Float?): LineCrossing {
    val firstOver: Int = if (limitY == null) -1 else indexOfFirst { point: ChartPoint -> point.y < limitY }
    if (limitY == null || firstOver < 1) return LineCrossing(under = this, over = emptyList())

    val before: ChartPoint = this[firstOver - 1]
    val after: ChartPoint = this[firstOver]
    val share: Float = (before.y - limitY) / (before.y - after.y)
    val onLimit = ChartPoint(x = before.x + (after.x - before.x) * share, y = limitY)
    return LineCrossing(under = take(firstOver) + onLimit, over = listOf(onLimit) + drop(firstOver))
}
