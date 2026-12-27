package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason

const val BACKUP_DESTINATION_DISCLOSURE: String =
    "Tu respaldo va a llevar TODO lo que hay en este teléfono a esta cuenta, incluso lo que " +
        "registraste con otra cuenta: cerrar sesión no borra nada de acá."

const val BACKUP_DESTINATION_DISCLOSURE_ACTION: String = "Entendido, respaldar"

const val LOCAL_ONLY_SENTENCE: String =
    "Tu data no sale de este teléfono: si lo pierdes o lo cambias sin exportar, se va con él."

const val BACKUP_LOADING_SENTENCE: String = "Cargando el estado de tu respaldo…"

private const val RETRY_ACTION: String = "intenta de nuevo"

fun BackupRowUi.toSentence(): String = when (this) {
    BackupRowUi.BackingUp -> "Estoy respaldando tu data en la nube…"
    BackupRowUi.NeedsAccount -> "Tu data vive en este teléfono: inicia sesión para respaldarla en la nube."
    BackupRowUi.DisclosurePending -> "Falta tu confirmación para respaldar en esta cuenta."
    BackupRowUi.Never -> "Aún no tengo registro de un respaldo de este teléfono en esta cuenta."
    BackupRowUi.Unreadable -> "No pude leer el estado de tu respaldo."
    is BackupRowUi.Failed -> failedSentence(reason.toFailureAction(), lastSnapshot)
    is BackupRowUi.Stale -> "${lastBackupClause(daysSinceLastBackup)} y hay cambios sin respaldar."
    is BackupRowUi.UpToDate -> "${lastBackupClause(daysSinceLastBackup)}."
}

private fun lastBackupClause(days: Int): String = "Tu último respaldo es de ${daysAgoLabel(days)}"

private fun failedSentence(action: String?, lastSnapshot: LastSnapshot): String = when (lastSnapshot) {
    LastSnapshot.None -> "No pude respaldar y no tengo registro de otro: ${action ?: RETRY_ACTION}."

    LastSnapshot.AgeUnknown -> "No pude respaldar: ${action ?: RETRY_ACTION}."

    is LastSnapshot.DaysAgo -> {
        val remedy: String = action?.let { text -> ": $text" }.orEmpty()
        "${lastBackupClause(lastSnapshot.days)} y no pude actualizarlo$remedy."
    }
}

internal fun daysAgoLabel(days: Int): String = when (days) {
    0 -> "hoy"
    1 -> "ayer"
    else -> "hace $days días"
}

private fun BackupFailureReason?.toFailureAction(): String? = when (this) {
    BackupFailureReason.Network -> "revisa tu conexión"

    BackupFailureReason.Unauthorized -> "vuelve a iniciar sesión"

    BackupFailureReason.Busy,
    BackupFailureReason.Serialization,
    BackupFailureReason.Unverified,
    BackupFailureReason.RemoteRejected,
    BackupFailureReason.Unknown,
    BackupFailureReason.LocalDatabase,
    null,
    -> null
}
