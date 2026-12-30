package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.preview.OnlyOnPhone
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.feature.profile.phrase.countClause
import com.emm.justchill.feature.profile.phrase.joinedClauses
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

internal fun copyMomentText(takenAt: LocalDateTime, today: LocalDate): String {
    val day: String = SpanishDateFormat.dayShortMonth(takenAt.date)
    val year: String = if (takenAt.year == today.year) "" else " ${takenAt.year}"
    return "$day$year, ${takenAt.hour}:${takenAt.minute.toString().padStart(2, '0')}"
}

internal fun ReplaceQuestion.lossSentence(): String {
    val lost: OnlyOnPhone = preview.onlyOnPhone
    val clauses: List<String> = lost.countedClauses()
    val isOne: Boolean = lost.movements + lost.debts + lost.paymentsOfDebtsThatStay == 1
    return when {
        clauses.isNotEmpty() && isOne -> "${clauses.single()} solo está aquí. ${fateOfOne()}"
        clauses.isNotEmpty() -> "${joinedClauses(clauses)} solo están aquí. ${fateOfMany()}"
        lost.namedLines().isNotEmpty() -> "Esto solo está aquí. ${fateOfOne()}"
        else -> "Nada de lo que tienes aquí falta en esa copia. Lo que cambiaste después vuelve a como estaba."
    }
}

internal fun ReplaceQuestion.unreadSentence(): String? {
    val unread: Int = preview.unreadRowsOfCopy
    if (unread == 0) return null
    val ending: String = if (unread == 1) "No vas a traerla." else "No vas a traerlas."
    return "No pudimos leer ${countClause(unread, "cosa", "cosas")} de esta copia. $ending"
}

internal fun ReplaceFailure.toText(): String = when (this) {
    ReplaceFailure.PhoneChanged -> "Algo cambió en este teléfono mientras tanto. Mira otra vez antes de reemplazar."
    ReplaceFailure.PhoneNotRead -> "No pudimos volver a revisar este teléfono. No cambió nada."
    ReplaceFailure.SaveFailed -> "No pudimos guardar el archivo. Lo de este teléfono no cambió."
    ReplaceFailure.SaveIncomplete -> "El archivo quedó incompleto y no sirve como copia. Lo de este teléfono no cambió."
    ReplaceFailure.RestoreFailed -> "No se pudo reemplazar. Lo de este teléfono no cambió."
}

private fun ReplaceQuestion.fateOfOne(): String = if (hasSavedPhoneFirst) {
    "Se borra de este teléfono y queda en el archivo que guardaste."
} else {
    "Se borra y no se puede recuperar."
}

private fun ReplaceQuestion.fateOfMany(): String = if (hasSavedPhoneFirst) {
    "Se borran de este teléfono y quedan en el archivo que guardaste."
} else {
    "Se borran y no se pueden recuperar."
}
