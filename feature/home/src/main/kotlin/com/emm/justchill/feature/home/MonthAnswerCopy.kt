package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import kotlinx.datetime.LocalDate

internal fun MonthAnswer.spendLabel(): String = if (isClosed) "Gastaste en ${month.inSentence()}" else "Gastaste"

internal fun MonthAnswer.supportSentence(): String? = when (reference) {
    is LineReference.MonthBefore -> comparisonWith(reference)
    LineReference.FirstDayOfLedger -> "Contando desde el ${today.dayOfMonth()}"
    LineReference.NothingToCompare -> if (isClosed) null else "En lo que va de ${month.inSentence()}"
}

internal fun MonthAnswer.spokenLine(): String {
    val total: String = if (isClosed) {
        "Gastaste ${spend.inSoles()} en ${month.inSentence()}"
    } else {
        "Llevas ${spendUntilToday.inSoles()} gastados al ${today.dayOfMonth()}"
    }
    return when (reference) {
        is LineReference.MonthBefore -> "$total, ${comparisonWith(reference, same = "lo mismo")}"
        LineReference.FirstDayOfLedger -> "$total, contando desde el ${today.dayOfMonth()}"
        LineReference.NothingToCompare -> total
    }
}

private fun MonthAnswer.comparisonWith(monthBefore: LineReference.MonthBefore, same: String = "Lo mismo"): String {
    val difference: Money = monthBefore.difference
    val reference: String = if (isClosed) "en ${monthBefore.month.inSentence()}" else "hace un mes"
    return when {
        difference.cents < 0L -> "${difference.inSoles()} menos que $reference"
        difference.cents > 0L -> "${difference.inSoles()} más que $reference"
        else -> "$same que $reference"
    }
}

private fun Money.inSoles(): String = formatNeutral(format())

private fun YearMonth.inSentence(): String = SpanishDateFormat.fullMonth(month)

private fun LocalDate.dayOfMonth(): String = "$day de ${SpanishDateFormat.fullMonth(month)}"
