package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.feature.profile.replace.copyMomentText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

internal const val WHAT_IS_KEPT_AND_WHERE: String =
    "Cuando sales de la app y algo cambió, guardamos una copia de todo lo que anotaste. " +
        "Va a una carpeta de tu Google Drive que solo abre JustChill, y nosotros no podemos verla."

internal const val WHEN_CHANGES_ARE_KEPT: String = "Se guardan solos cuando sales de la app y hay internet."

internal const val WHAT_DELETING_DOES: String =
    "Se borran de tu Google Drive las de este teléfono y las de cualquier otro. No se puede deshacer. " +
        "Este teléfono deja de guardar copias, y lo que anotaste sigue aquí."

internal const val TURNED_OFF: String = "Ya no guardamos copias. Las que están en tu Drive se quedan ahí"
internal const val NO_COPIES: String = "No hay copias en tu Google Drive"
internal const val COPIES_DELETED: String = "Borramos tus copias de Google Drive"

internal fun DriveCopyMemory.rowLine(today: LocalDate, zone: TimeZone): String {
    if (!isOn) return "Apagada"
    return lastCopyMoment(today, zone)?.let { moment: String -> "La última, $moment" } ?: "Todavía sin copia"
}

internal fun DriveCopyMemory.lastCopyMoment(today: LocalDate, zone: TimeZone): String? =
    ledgerReadAt?.let { readAt: Instant -> copyMomentText(readAt.toLocalDateTime(zone), today) }

internal fun DriveCopyPage.On.title(): String = when (this) {
    is DriveCopyPage.NothingToKeep -> "Todavía no hay nada que guardar"
    is DriveCopyPage.Copying -> "Guardando tu copia…"
    is DriveCopyPage.Waiting -> if (isUpToDate) "Al día" else "Falta guardar tus cambios"
}

internal fun DriveCopyPage.On.lastCopyLine(): String {
    if (lastCopy != null) return "Última copia: $lastCopy"
    return when (this) {
        is DriveCopyPage.NothingToKeep -> "Cuando anotes algo, haremos tu primera copia."

        is DriveCopyPage.Copying,
        is DriveCopyPage.Waiting,
        -> "Todavía no hay una copia de lo que tienes ahora."
    }
}

internal fun DriveCopyPage.Waiting.failureLine(): String? = when (failure) {
    null -> null

    DriveCopyFailure.AccessLost ->
        "Google ya no nos da permiso para guardar en tu Drive. Conéctalo otra vez para seguir."

    DriveCopyFailure.DriveFull -> if (isUpToDate) {
        "Tu cuenta de Google está llena. Tu última copia ya tiene todo. Libera espacio para las que vienen."
    } else {
        "Tu cuenta de Google está llena. Libera espacio y toca «Guardar ahora»."
    }

    DriveCopyFailure.NoNetwork -> if (isUpToDate) {
        "No había internet para guardar otra copia. La última ya tiene todo."
    } else {
        "No había internet. Lo intentaremos otra vez cuando vuelva."
    }

    DriveCopyFailure.Unknown -> if (isUpToDate) {
        "No pudimos guardar otra copia. La última ya tiene todo."
    } else {
        "No pudimos guardar tu copia. Lo intentaremos otra vez."
    }
}

internal fun DriveCopyDeletion.title(): String = when {
    failure != null -> "¿Borrar las que faltan?"
    copyCount == 1 -> "¿Borrar tu única copia?"
    else -> "¿Borrar tus $copyCount copias?"
}

internal fun deletionFailureText(failure: DomainException): String =
    "No terminamos: las que faltan siguen en tu Drive. ${googleFailureText(failure)}"

internal fun googleFailureText(failure: DomainException): String = if (failure is DomainException.Unknown) {
    "Google no respondió. Prueba otra vez en un rato"
} else {
    failure.toUserMessage()
}
