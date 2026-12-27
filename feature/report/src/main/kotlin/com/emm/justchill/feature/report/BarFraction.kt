package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.transaction.TransactionType

internal fun barFraction(cents: Long, tallestCents: Long): Float =
    if (tallestCents == 0L) 0f else cents.toFloat() / tallestCents.toFloat()

internal fun List<MonthlyBarItem>.barFractions(type: TransactionType): List<Float> {
    val tallestCents: Long = maxOfOrNull { item -> item.amount(type) } ?: 0L
    return map { item -> barFraction(item.amount(type), tallestCents) }
}
