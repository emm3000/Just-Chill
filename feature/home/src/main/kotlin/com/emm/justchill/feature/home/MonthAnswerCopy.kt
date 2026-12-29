package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money

internal fun MonthAnswer.answerLabel(): String {
    val limit: LineReference.Limit? = limitStillRunning
    return when {
        limit != null -> if (limit.isOver) "Te pasaste" else "Te quedan"
        isClosed -> "Gastaste en ${month.inSentence()}"
        else -> "Gastaste"
    }
}

internal fun MonthAnswer.answerAmount(): Money = limitStillRunning?.distance ?: spend

internal fun MonthAnswer.supportSentence(): String? = when (reference) {
    is LineReference.Limit -> limitSentence(reference)
    is LineReference.MonthBefore -> comparisonWith(reference)
    is LineReference.UnreadableLimit -> null
    LineReference.FirstDayOfLedger -> sinceToday()
    LineReference.NothingToCompare -> if (isClosed) null else "En lo que va de ${month.inSentence()}"
}

internal fun MonthAnswer.spokenLine(): String {
    val total: String = when {
        isClosed -> "Gastaste ${spend.inSoles()} en ${month.inSentence()}"
        limit != null -> "Llevas ${spend.inSoles()} gastados en ${month.inSentence()}"
        else -> "Llevas ${spendUntilToday.inSoles()} gastados al ${today.dayOfMonth()}"
    }
    return when (reference) {
        is LineReference.Limit -> "$total${spokenLimit(reference)}"
        is LineReference.MonthBefore -> "$total, ${comparisonWith(reference, same = "lo mismo")}"
        LineReference.FirstDayOfLedger -> "$total, contando desde el ${today.dayOfMonth()}"
        is LineReference.UnreadableLimit, LineReference.NothingToCompare -> total
    }
}

internal fun MonthAnswer.sinceToday(): String = "Contando desde el ${today.dayOfMonth()}"

private fun MonthAnswer.comparisonWith(monthBefore: LineReference.MonthBefore, same: String = "Lo mismo"): String =
    monthBefore.difference.asDifferenceWith(
        reference = if (isClosed) "en ${monthBefore.month.inSentence()}" else "hace un mes",
        same = same,
    )
