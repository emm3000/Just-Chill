package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import kotlin.math.hypot

private const val FIRST_MOVEMENT_HEADROOM: Float = 2.6f

internal data class MonthLineShape(
    val line: List<ChartPoint>,
    val lineOverLimit: List<ChartPoint>,
    val ground: List<ChartPoint>,
    val monthBefore: List<ChartPoint>,
    val dot: ChartPoint,
    val limit: LimitMark?,
)

internal fun monthLineShape(answer: MonthAnswer, frame: ChartFrame): MonthLineShape {
    val thisMonth: List<Float> = answer.runningSpend.fromZero()
    val peak: Float = answer.peak()
    val scale = ChartScale(days = answer.month.dates().size, peak = peak, frame = frame)
    val limit: LimitMark? = answer.limit?.let { reference: LineReference.Limit ->
        val amount: Float = reference.amount.cents.toFloat()
        LimitMark(y = scale.pointOf(day = 0f, amount = amount).y, isTop = amount == peak)
    }
    val dot: ChartPoint = scale.pointOf(day = thisMonth.lastIndex.toFloat(), amount = thisMonth.last())
    if (answer.isFirstDayOfLedger) {
        return MonthLineShape(
            line = emptyList(),
            lineOverLimit = emptyList(),
            ground = emptyList(),
            monthBefore = emptyList(),
            dot = dot,
            limit = limit,
        )
    }

    val curve: List<ChartPoint> = smoothCurve(thisMonth).map { point -> scale.pointOf(point.x, point.y) }
    val line: List<ChartPoint> = curve.endingBefore(dot, frame.gapBeforeDot)
    val crossing: LineCrossing = line.crossing(limit?.y.takeUnless { answer.isClosed })
    return MonthLineShape(
        line = crossing.under,
        lineOverLimit = crossing.over,
        ground = if (line.isEmpty()) emptyList() else curve,
        monthBefore = smoothCurve(answer.monthBeforeFromZero()).map { point -> scale.pointOf(point.x, point.y) },
        dot = dot,
        limit = limit,
    )
}

private fun MonthAnswer.peak(): Float = when (reference) {
    is LineReference.Limit -> maxOf(reference.amount.cents.toFloat(), spendWithHeadroom(reference.isFirstDayOfLedger))
    is LineReference.MonthBefore -> maxOf(spendUntilToday.cents, reference.runningSpend.last().cents).toFloat()
    is LineReference.UnreadableLimit -> spendWithHeadroom(reference.isFirstDayOfLedger)
    LineReference.FirstDayOfLedger -> spendWithHeadroom(isFirstDay = true)
    LineReference.NothingToCompare -> spendUntilToday.cents.toFloat()
}

private fun MonthAnswer.spendWithHeadroom(isFirstDay: Boolean): Float =
    spendUntilToday.cents * if (isFirstDay) FIRST_MOVEMENT_HEADROOM else 1f

private fun MonthAnswer.monthBeforeFromZero(): List<Float> = when (reference) {
    is LineReference.MonthBefore -> if (reference.hasLine) reference.runningSpend.fromZero() else emptyList()

    is LineReference.Limit,
    is LineReference.UnreadableLimit,
    LineReference.FirstDayOfLedger,
    LineReference.NothingToCompare,
    -> emptyList()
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
