package com.emm.justchill.feature.home

private const val STEPS_PER_DAY: Int = 6
private const val STEEPEST_SLOPE: Float = 3f

internal fun smoothCurve(totals: List<Float>): List<ChartPoint> {
    if (totals.size < 2) return emptyList()

    val rises: List<Float> = totals.zipWithNext { before: Float, after: Float -> after - before }
    val slopes: List<Float> = slopesWithoutOvershoot(rises)
    val points: List<ChartPoint> = rises.indices.flatMap { day: Int ->
        (0 until STEPS_PER_DAY).map { step: Int ->
            val share: Float = step.toFloat() / STEPS_PER_DAY
            ChartPoint(
                x = day + share,
                y = hermite(share, totals[day], totals[day + 1], slopes[day], slopes[day + 1]),
            )
        }
    }
    return points + ChartPoint(x = totals.lastIndex.toFloat(), y = totals.last())
}

private fun slopesWithoutOvershoot(rises: List<Float>): List<Float> {
    val inner: List<Float> = rises.zipWithNext { before: Float, after: Float ->
        if (before == 0f || after == 0f) {
            0f
        } else {
            minOf((before + after) / 2, STEEPEST_SLOPE * before, STEEPEST_SLOPE * after)
        }
    }
    return listOf(rises.first()) + inner + rises.last()
}

private fun hermite(share: Float, start: Float, end: Float, startSlope: Float, endSlope: Float): Float {
    val square: Float = share * share
    val cube: Float = square * share
    val endWeight: Float = 3 * square - 2 * cube
    return start * (1 - endWeight) +
        end * endWeight +
        startSlope * (cube - 2 * square + share) +
        endSlope * (cube - square)
}
