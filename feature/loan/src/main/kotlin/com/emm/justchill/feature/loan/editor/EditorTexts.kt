package com.emm.justchill.feature.loan.editor

internal fun EditorWriteFailure.message(record: String): String = when (this) {
    EditorWriteFailure.NotSaved -> "No se guardó. Prueba otra vez"

    EditorWriteFailure.NotReadAgain -> "No pudimos leer $record y no se guardó. Prueba otra vez"

    EditorWriteFailure.ChangedMeanwhile ->
        "Algo cambió mientras editabas $record y no se guardó. Revisa y prueba otra vez"

    EditorWriteFailure.DayAhead -> "Ese día aún no llega. Elige otro"

    EditorWriteFailure.NotDeleted -> "No se borró. Prueba otra vez"
}
