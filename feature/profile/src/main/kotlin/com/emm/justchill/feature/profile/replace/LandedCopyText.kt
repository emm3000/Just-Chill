package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.CopySource
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.feature.profile.phrase.DEBTS
import com.emm.justchill.feature.profile.phrase.MOVEMENTS
import com.emm.justchill.feature.profile.phrase.countClauses
import com.emm.justchill.feature.profile.phrase.joinedClauses
import kotlinx.datetime.LocalDate

internal fun LandedCopy.toText(): String {
    val landed: List<String> = countClauses(movements to MOVEMENTS, debts to DEBTS)
    val opening: String = "Volvió tu copia del ${dayText(copyDay, today)}"
    val whatLanded: String = if (landed.isEmpty()) opening else "$opening, con ${joinedClauses(landed)}"
    return when (source) {
        CopySource.File -> whatLanded
        CopySource.Drive -> "$whatLanded. Este teléfono ahora guarda sus copias en tu Drive"
    }
}

private fun dayText(day: LocalDate, today: LocalDate): String {
    val dayAndMonth: String = "${day.day} de ${SpanishDateFormat.fullMonth(day.month)}"
    return if (day.year == today.year) dayAndMonth else "$dayAndMonth de ${day.year}"
}
