package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.titlecaseFirstChar
import com.emm.justchill.feature.profile.cloud.CopyMoment
import com.emm.justchill.feature.profile.cloud.dayText
import com.emm.justchill.feature.profile.identity.SessionUiState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.isoDayNumber

internal const val FORK_RULE: String = "Anota en un solo teléfono: lo que anotes en otro no llega a este."
internal const val KEEP_THE_PHONE: String = "Seguir con lo de este teléfono"
internal const val COST_OF_KEEPING_THE_PHONE: String =
    "La copia de hoy pasa a ser la de este teléfono. Las de antes se quedan."

private const val PICK_AN_EARLIER_ONE: String = "Si borraste algo sin querer, elige una de antes."

internal fun whoseCopies(session: SessionUiState): String {
    val email: String? = session.emailOrNull()
    return if (email == null) PICK_AN_EARLIER_ONE else "De $email. $PICK_AN_EARLIER_ONE"
}

internal fun noCopiesText(session: SessionUiState): String {
    val email: String? = session.emailOrNull()
    val question: String = "¿Las guardaste con otro correo?"
    return if (email == null) question else "Entraste con $email. $question"
}

internal fun CloudSnapshot.dayTitle(today: LocalDate): String {
    val moment = CopyMoment(takenAt = takenAtLocalTime, today = today)
    val weekday: String = SpanishDateFormat.fullWeekday(takenAtLocalTime.date.dayOfWeek.isoDayNumber)
    return when (moment.daysAgo) {
        0 -> "Hoy"
        1 -> "Ayer"
        else -> "${weekday.titlecaseFirstChar()} ${moment.dayText()}"
    }
}

internal fun LocalDateTime.hourText(): String = "$hour:${minute.toString().padStart(2, '0')}"

private fun SessionUiState.emailOrNull(): String? = (this as? SessionUiState.SignedIn)?.email
