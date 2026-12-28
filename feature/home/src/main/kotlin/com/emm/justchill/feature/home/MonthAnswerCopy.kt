package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import kotlinx.datetime.LocalDate

internal fun MonthAnswer.supportSentence(): String = when (reference) {
    is LineReference.MonthBefore -> comparisonWithAMonthAgo(reference.difference)
    LineReference.FirstDayOfLedger -> "Contando desde el ${today.dayOfMonth()}"
    LineReference.NothingToCompare -> "En lo que va de ${SpanishDateFormat.fullMonth(today.month)}"
}

internal fun MonthAnswer.spokenLine(): String {
    val soFar: String = "Llevas ${spendUntilToday.inSoles()} gastados al ${today.dayOfMonth()}"
    return when (reference) {
        is LineReference.MonthBefore -> "$soFar, ${comparisonWithAMonthAgo(reference.difference, same = "lo mismo")}"
        LineReference.FirstDayOfLedger -> "$soFar, contando desde el ${today.dayOfMonth()}"
        LineReference.NothingToCompare -> soFar
    }
}

private fun comparisonWithAMonthAgo(difference: Money, same: String = "Lo mismo"): String = when {
    difference.cents < 0L -> "${difference.inSoles()} menos que hace un mes"
    difference.cents > 0L -> "${difference.inSoles()} más que hace un mes"
    else -> "$same que hace un mes"
}

private fun Money.inSoles(): String = formatNeutral(format())

private fun LocalDate.dayOfMonth(): String = "$day de ${SpanishDateFormat.fullMonth(month)}"
