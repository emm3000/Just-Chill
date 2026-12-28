package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money

private const val WHOLE: Long = 100L

internal fun wholePercents(parts: List<Money>): List<Int> {
    val total: Long = parts.sumOf(Money::cents)
    if (total == 0L) return parts.map { 0 }

    val roundedDown: List<Long> = parts.map { part: Money -> part.cents * WHOLE / total }
    val missing: Int = (WHOLE - roundedDown.sum()).toInt()
    val roundedUp: Set<Int> = parts.indices
        .sortedByDescending { index: Int -> parts[index].cents * WHOLE % total }
        .take(missing)
        .toSet()

    return roundedDown.mapIndexed { index: Int, percent: Long ->
        if (index in roundedUp) percent.toInt() + 1 else percent.toInt()
    }
}
