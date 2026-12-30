package com.emm.justchill.feature.profile

import com.emm.justchill.feature.profile.replace.toText

fun ProfileMessage.toText(): String = when (this) {
    ProfileMessage.ExportDone -> "Listo, tu copia quedó guardada."
    ProfileMessage.ExportFailed -> "No pudimos guardar tu copia. Prueba otra vez."
    ProfileMessage.ExportIncomplete -> "El archivo quedó incompleto y no sirve como copia. Guárdala otra vez."
    ProfileMessage.CsvExportFailed -> "No pudimos armar la tabla. Prueba otra vez."
    is ProfileMessage.ImportDone -> copy.toText()
    ProfileMessage.ImportFailed -> "No pudimos traer la copia. Lo de este teléfono no cambió."
    ProfileMessage.OperationInProgress -> "Espera a que termine la operación en curso."
}
