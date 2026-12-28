package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import kotlin.math.hypot

private const val FIRST_MOVEMENT_HEADROOM: Float = 2.6f

internal data class MonthLineShape(
    val line: List<ChartPoint>,
    val ground: List<ChartPoint>,
    val monthBefore: List<ChartPoint>,
    val today: ChartPoint,
)

internal fun monthLineShape(answer: MonthAnswer, frame: ChartFrame): MonthLineShape {
    val thisMonth: List<Float> = answer.runningSpend.fromZero()
    val scale = ChartScale(days = answer.month.dates().size, peak = answer.peak(), frame = frame)
    val dot: ChartPoint = scale.pointOf(day = thisMonth.lastIndex.toFloat(), amount = thisMonth.last())
    if (answer.reference == LineReference.FirstDayOfLedger) {
        return MonthLineShape(line = emptyList(), ground = emptyList(), monthBefore = emptyList(), today = dot)
    }

    val curve: List<ChartPoint> = smoothCurve(thisMonth).map { point -> scale.pointOf(point.x, point.y) }
    val line: List<ChartPoint> = curve.endingBefore(dot, frame.gapBeforeDot)
    return MonthLineShape(
        line = line,
        ground = if (line.isEmpty()) emptyList() else curve,
        monthBefore = smoothCurve(answer.monthBeforeFromZero()).map { point -> scale.pointOf(point.x, point.y) },
        today = dot,
    )
}

private fun MonthAnswer.peak(): Float = when (reference) {
    is LineReference.MonthBefore -> maxOf(spendUntilToday.cents, reference.runningSpend.last().cents).toFloat()
    LineReference.FirstDayOfLedger -> spendUntilToday.cents * FIRST_MOVEMENT_HEADROOM
    LineReference.NothingToCompare -> spendUntilToday.cents.toFloat()
}

private fun MonthAnswer.monthBeforeFromZero(): List<Float> = when (reference) {
    is LineReference.MonthBefore -> if (reference.hasLine) reference.runningSpend.fromZero() else emptyList()
    LineReference.FirstDayOfLedger, LineReference.NothingToCompare -> emptyList()
}

private fun List<Money>.fromZero(): List<Float> = listOf(0f) + map { total: Money -> total.cents.toFloat() }

private fun List<ChartPoint>.endingBefore(dot: ChartPoint, gap: Float): List<ChartPoint> {
    val lastOutside: Int = indexOfLast { point: ChartPoint -> point.distanceTo(dot) >= gap }
    if (lastOutside <= 0) return emptyList()

    val outside: ChartPoint = this[lastOutside]
    val inside: ChartPoint = this[lastOutside + 1]
    val outsideDistance: Float = outside.distanceTo(dot)
    val share: Float = (outsideDistance - gap) / (outsideDistance - inside.distanceTo(dot))
    val end = ChartPoint(
        x = outside.x + (inside.x - outside.x) * share,
        y = outside.y + (inside.y - outside.y) * share,
    )
    return take(lastOutside + 1) + end
}

private fun ChartPoint.distanceTo(other: ChartPoint): Float = hypot(x - other.x, y - other.y)
