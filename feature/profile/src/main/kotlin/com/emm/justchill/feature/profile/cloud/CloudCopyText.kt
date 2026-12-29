package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.feature.profile.phrase.FORK_RULE

const val CLOUD_COPY_LOADING_TITLE: String = "Viendo cómo está tu copia…"

private const val MADE_BY_ITSELF: String = "Se hace sola cuando hay internet."
private const val BRING_IT_ELSEWHERE: String = "En otro teléfono, entra con la misma cuenta y tráela."
private const val RETRY_REMEDY: String = "Vuelve a intentar."

data class CloudCopyText(val title: String, val detail: String)

internal fun CloudCopyStatus.toText(): CloudCopyText = when (this) {
    CloudCopyStatus.Loading -> CloudCopyText(CLOUD_COPY_LOADING_TITLE, "Un momento.")

    CloudCopyStatus.NeedsAccount -> CloudCopyText("Sin cuenta", "Entra con tu cuenta para guardar una copia.")

    CloudCopyStatus.ConsentPending ->
        CloudCopyText("Falta tu permiso", "Antes de subir nada te decimos dónde queda.")

    CloudCopyStatus.AwaitingDecision -> CloudCopyText(
        "Tu cuenta ya tiene copias",
        "Son de otro teléfono o de antes de instalar la app. La de aquí no se sube hasta que elijas.",
    )

    CloudCopyStatus.Uploading -> CloudCopyText("Subiendo tu copia…", "Puedes seguir usando la app.")

    CloudCopyStatus.NothingToCopy ->
        CloudCopyText("Todavía no hay nada que copiar", "Tu copia se hace sola cuando anotes algo.")

    CloudCopyStatus.NotMadeYet -> CloudCopyText("Falta una copia de este teléfono", MADE_BY_ITSELF)

    CloudCopyStatus.Unreadable -> CloudCopyText("No sabemos cómo está", "No pudimos leer el estado de tu copia.")

    is CloudCopyStatus.Failed ->
        CloudCopyText("No se pudo subir", "${earlier.toFailureOpening()}${reason.toRemedy()}")

    is CloudCopyStatus.OfTheLastCopy -> toTextOfTheLastCopy()
}

private fun CloudCopyStatus.OfTheLastCopy.toTextOfTheLastCopy(): CloudCopyText = when (this) {
    is CloudCopyStatus.Stale -> CloudCopyText(
        "Tu copia tiene ${moment.daysAgo} días",
        "Lo que anotaste después no está guardado en la nube.",
    )

    is CloudCopyStatus.TakenByAnotherPhone -> CloudCopyText(
        "La copia de este teléfono ya no está",
        "Era ${moment.ofWhen()}. Otro teléfono guarda en tu cuenta y su copia tomó el lugar. $FORK_RULE",
    )

    is CloudCopyStatus.SharedWithAnotherPhone -> CloudCopyText(
        "Otro teléfono guarda en tu cuenta",
        "La última copia que conoce este es ${moment.ofWhen()}, y la del otro puede tomar su lugar. $FORK_RULE",
    )

    is CloudCopyStatus.NotConfirmed -> CloudCopyText(
        "No pudimos ver tu copia en la nube",
        "La última que conoce este teléfono es ${moment.ofWhen()}. $MADE_BY_ITSELF",
    )

    is CloudCopyStatus.UpToDate -> CloudCopyText(
        "Tu copia está al día",
        "La última es ${moment.ofWhen()}. $MADE_BY_ITSELF $BRING_IT_ELSEWHERE $FORK_RULE",
    )

    is CloudCopyStatus.BroughtBack ->
        CloudCopyText("Tu copia está al día", "Es la copia ${moment.ofWhen()}, la que trajiste a este teléfono.")
}

internal fun CloudCopyStatus.toNoticeText(): CloudCopyText = when (this) {
    is CloudCopyStatus.Stale -> toText().copy(
        detail = "Si pierdes el teléfono, pierdes lo que anotaste desde el ${moment.dayText()}.",
    )

    else -> toText()
}

internal fun CloudCopyStatus.toLine(): String = when (this) {
    CloudCopyStatus.NeedsAccount -> "Entra con tu cuenta para guardar una copia"

    is CloudCopyStatus.Stale -> "La última, ${daysAgoLabel(moment.daysAgo)}"

    is CloudCopyStatus.NotConfirmed -> "Sin confirmar, la última es de ${daysAgoLabel(moment.daysAgo)}"

    is CloudCopyStatus.UpToDate -> "La última, ${daysAgoLabel(moment.daysAgo)}"

    is CloudCopyStatus.BroughtBack -> "La que trajiste, de ${daysAgoLabel(moment.daysAgo)}"

    CloudCopyStatus.Loading,
    CloudCopyStatus.ConsentPending,
    CloudCopyStatus.AwaitingDecision,
    CloudCopyStatus.Uploading,
    CloudCopyStatus.NothingToCopy,
    CloudCopyStatus.NotMadeYet,
    CloudCopyStatus.Unreadable,
    is CloudCopyStatus.TakenByAnotherPhone,
    is CloudCopyStatus.SharedWithAnotherPhone,
    is CloudCopyStatus.Failed,
    -> toText().title
}

internal fun daysAgoLabel(days: Int): String = when (days) {
    0 -> "hoy"
    1 -> "ayer"
    else -> "hace $days días"
}

private fun EarlierCopy.toFailureOpening(): String = when (this) {
    EarlierCopy.NoRecord -> "No hay registro de otra copia. "
    EarlierCopy.Unread -> ""
    EarlierCopy.TakenByAnotherPhone -> "Tu copia anterior ya no está, otro teléfono guarda en tu cuenta. "
    is EarlierCopy.NotConfirmed -> "Tu copia anterior es ${moment.ofWhen()}. "
    is EarlierCopy.Kept -> "Tu copia anterior sigue ahí, es ${moment.ofWhen()}. "
}

private fun BackupFailureReason?.toRemedy(): String = when (this) {
    BackupFailureReason.Network -> "Revisa tu internet y vuelve a intentar."

    BackupFailureReason.Unauthorized -> "Cierra sesión y vuelve a entrar."

    BackupFailureReason.Busy,
    BackupFailureReason.Serialization,
    BackupFailureReason.Unverified,
    BackupFailureReason.RemoteRejected,
    BackupFailureReason.Unknown,
    BackupFailureReason.LocalDatabase,
    null,
    -> RETRY_REMEDY
}
