package com.emm.justchill.feature.home

internal fun topOfStartLabel(dotY: Float, labelHeight: Float, limitY: Float?, frame: ChartFrame, gap: Float): Float {
    val lowest: Float = frame.height - labelHeight
    val besideDot: Float = (dotY - labelHeight / 2).coerceIn(0f, lowest)
    val isCrossed: Boolean = limitY != null && limitY > besideDot - gap && limitY < besideDot + labelHeight + gap
    if (limitY == null || !isCrossed) return besideDot
    val hasMoreRoomAbove: Boolean = limitY > frame.height / 2
    return (if (hasMoreRoomAbove) limitY - gap - labelHeight else limitY + gap).coerceIn(0f, lowest)
}
