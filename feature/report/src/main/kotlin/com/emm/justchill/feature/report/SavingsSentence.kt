package com.emm.justchill.feature.report

import kotlin.math.abs

private const val ALL_THAT_CAME_IN_PERCENT: Long = 100L

internal fun savingsSentence(ratePercent: Int, deltaPoints: Int?): String = if (ratePercent < 0) {
    val spentPercent: Long = ALL_THAT_CAME_IN_PERCENT - ratePercent
    val spentDeltaPoints: Long? = deltaPoints?.let { points -> -points.toLong() }
    "Gastaste el $spentPercent% de lo que entró${pointsClause(spentDeltaPoints)}."
} else {
    "Ahorraste el $ratePercent% de lo que entró${pointsClause(deltaPoints?.toLong())}."
}

private fun pointsClause(deltaPoints: Long?): String = when {
    deltaPoints == null -> " en los últimos $TRENDS_WINDOW_MONTHS meses"
    deltaPoints > 0L -> ", ${pointsText(deltaPoints)} más que en los $TRENDS_WINDOW_MONTHS meses previos"
    deltaPoints < 0L -> ", ${pointsText(deltaPoints)} menos que en los $TRENDS_WINDOW_MONTHS meses previos"
    else -> ", lo mismo que en los $TRENDS_WINDOW_MONTHS meses previos"
}

private fun pointsText(deltaPoints: Long): String {
    val points: Long = abs(deltaPoints)
    return if (points == 1L) "1 punto" else "$points puntos"
}
