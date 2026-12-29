package com.emm.justchill.feature.loan.editor

internal fun LoanWriteFailure.message(record: String): String = when (this) {
    LoanWriteFailure.NotSaved -> "No se guardó. Prueba otra vez"

    LoanWriteFailure.ChangedMeanwhile ->
        "Algo cambió mientras editabas $record y no se guardó. Revisa y prueba otra vez"

    LoanWriteFailure.DayAhead -> "Ese día aún no llega. Elige otro"

    LoanWriteFailure.NotDeleted -> "No se borró. Prueba otra vez"
}
