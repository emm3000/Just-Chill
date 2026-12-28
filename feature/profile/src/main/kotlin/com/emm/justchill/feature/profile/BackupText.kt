package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason

const val BACKUP_LOADING_TITLE: String = "Viendo cómo está tu copia…"

private const val FAILED_TITLE: String = "No se pudo subir"
private const val RETRY_REMEDY: String = "Vuelve a intentar."

data class BackupText(val title: String, val detail: String)

internal val loadingBackupText: BackupText = BackupText(BACKUP_LOADING_TITLE, "Un momento.")

internal fun BackupRowUi.toText(): BackupText = when (this) {
    BackupRowUi.NeedsAccount -> BackupText("Sin cuenta", "Entra con tu cuenta para guardar una copia")

    BackupRowUi.DisclosurePending -> BackupText("Falta tu permiso", "Antes de subir nada te decimos dónde queda.")

    BackupRowUi.BackingUp -> BackupText("Subiendo tu copia…", "Puedes seguir usando la app.")

    BackupRowUi.Never -> BackupText(
        "No tenemos registro de una copia",
        "Puede haber una hecha con otro teléfono o antes de reinstalar la app.",
    )

    BackupRowUi.Unreadable -> BackupText("No sabemos cómo está", "No pudimos leer el estado de tu copia.")

    is BackupRowUi.Failed -> BackupText(FAILED_TITLE, "${lastSnapshot.toFailureOpening()}${reason.toRemedy()}")

    is BackupRowUi.Stale -> BackupText(
        "Tu copia tiene $daysSinceLastBackup días",
        "Si pierdes el teléfono, pierdes lo que anotaste después.",
    )

    is BackupRowUi.UpToDate -> BackupText(
        "Tu última copia es de ${daysAgoLabel(daysSinceLastBackup)}",
        "Está guardada en tu cuenta.",
    )
}

internal fun BackupRowUi.toLine(): String = when (this) {
    BackupRowUi.NeedsAccount -> "Entra con tu cuenta para guardar una copia"

    is BackupRowUi.Stale -> lastBackupLine(daysSinceLastBackup)

    is BackupRowUi.UpToDate -> lastBackupLine(daysSinceLastBackup)

    BackupRowUi.DisclosurePending,
    BackupRowUi.BackingUp,
    BackupRowUi.Never,
    BackupRowUi.Unreadable,
    is BackupRowUi.Failed,
    -> toText().title
}

internal fun daysAgoLabel(days: Int): String = when (days) {
    0 -> "hoy"
    1 -> "ayer"
    else -> "hace $days días"
}

private fun lastBackupLine(days: Int): String = "La última, ${daysAgoLabel(days)}"

private fun LastSnapshot.toFailureOpening(): String = when (this) {
    LastSnapshot.None -> "No tenemos registro de otra copia. "
    LastSnapshot.AgeUnknown -> ""
    is LastSnapshot.DaysAgo -> "Tu última copia es de ${daysAgoLabel(days)}. "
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
