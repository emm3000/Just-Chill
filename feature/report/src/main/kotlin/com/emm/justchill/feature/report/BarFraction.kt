package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money

private const val SMALLEST_VISIBLE_FRACTION: Float = 0.03f

internal fun barFraction(amount: Money, largest: Money): Float {
    if (amount.cents <= 0L) return 0f
    return (amount.cents.toFloat() / largest.cents.toFloat()).coerceIn(SMALLEST_VISIBLE_FRACTION, 1f)
}
