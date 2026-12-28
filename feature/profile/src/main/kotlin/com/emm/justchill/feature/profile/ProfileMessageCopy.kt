package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.feature.profile.replace.toText

fun ProfileMessage.toText(): String = when (this) {
    ProfileMessage.ExportDone -> "Listo, tu copia quedó guardada."
    ProfileMessage.ExportFailed -> "No pudimos guardar tu copia. Prueba otra vez."
    ProfileMessage.ExportIncomplete -> "El archivo quedó incompleto y no sirve como copia. Guárdala otra vez."
    ProfileMessage.CsvExportFailed -> "No pudimos armar la tabla. Prueba otra vez."
    is ProfileMessage.ImportDone -> copy.toText()
    ProfileMessage.ImportFailed -> "No pudimos traer la copia. Lo de este teléfono no cambió."
    ProfileMessage.OperationInProgress -> "Espera a que termine la operación en curso."
    is ProfileMessage.Backup -> backupText()
}

private fun ProfileMessage.Backup.backupText(): String = when (this) {
    ProfileMessage.BackupDone -> "Listo, tu copia está en la nube."
    is ProfileMessage.BackupFailed -> failedText(reason)
}

private fun failedText(reason: BackupFailureReason): String = when (reason) {
    BackupFailureReason.Network -> "No llegamos a la nube. Revisa tu internet y vuelve a intentar."
    BackupFailureReason.Unauthorized -> "Tu sesión venció. Cierra sesión y vuelve a entrar para hacer la copia."
    BackupFailureReason.Busy -> "Hay otra operación en curso. Tu copia se hace sola después."
    BackupFailureReason.Serialization -> "No pudimos armar tu copia. Es una falla de la app, no tuya."
    BackupFailureReason.RemoteRejected -> "La nube no aceptó tu copia. La app vuelve a intentar más tarde."
    BackupFailureReason.Unverified -> "Tu copia no llegó completa y la descartamos. La app vuelve a intentar sola."
    BackupFailureReason.LocalDatabase -> "No pudimos leer lo que hay en este teléfono para copiarlo."
    BackupFailureReason.Unknown -> "No se pudo hacer la copia. No es algo que hayas hecho mal."
}
