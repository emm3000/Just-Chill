package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.NumberFormatEs

private const val SOL: Long = 100L
private const val THOUSAND: Long = 1_000L
private const val MILLION: Long = 1_000_000L
private const val TENTHS: Long = 10L

internal fun Money.compactSoles(): String = when {
    cents < SOL -> "<1"
    inUnitsOf(1L) < THOUSAND -> NumberFormatEs.integer(inUnitsOf(1L))
    inUnitsOf(THOUSAND) < THOUSAND -> "${shortenedTo(THOUSAND)}k"
    else -> "${shortenedTo(MILLION)}M"
}

private fun Money.shortenedTo(soles: Long): String {
    val tenths: Long = roundedTo(soles * SOL / TENTHS)
    val isWhole: Boolean = tenths >= TENTHS * TENTHS || tenths % TENTHS == 0L
    return if (isWhole) NumberFormatEs.integer(inUnitsOf(soles)) else "${tenths / TENTHS}.${tenths % TENTHS}"
}

private fun Money.inUnitsOf(soles: Long): Long = roundedTo(soles * SOL)

private fun Money.roundedTo(unitCents: Long): Long = (cents + unitCents / 2) / unitCents
