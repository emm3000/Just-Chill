package com.emm.justchill.feature.home

internal class ChartScale(private val days: Int, private val peak: Float, private val frame: ChartFrame) {

    private val baseline: Float = frame.height - frame.bottomInset

    fun pointOf(day: Float, amount: Float): ChartPoint = ChartPoint(
        x = day / days * (frame.width - frame.endInset),
        y = if (peak > 0f) baseline - amount / peak * (baseline - frame.topInset) else baseline,
    )
}
