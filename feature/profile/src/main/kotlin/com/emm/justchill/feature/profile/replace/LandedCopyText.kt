package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.format.SpanishDateFormat
import kotlinx.datetime.LocalDate

internal fun importDoneText(done: ProfileMessage.ImportDone): String {
    val landed: List<String> = countClauses(done.movements to MOVEMENTS, done.debts to DEBTS)
    val opening: String = "Volvió tu copia del ${dayText(done.copyDay, done.today)}"
    return if (landed.isEmpty()) opening else "$opening, con ${joinedClauses(landed)}"
}

private fun dayText(day: LocalDate, today: LocalDate): String {
    val dayAndMonth: String = "${day.day} de ${SpanishDateFormat.fullMonth(day.month)}"
    return if (day.year == today.year) dayAndMonth else "$dayAndMonth de ${day.year}"
}
