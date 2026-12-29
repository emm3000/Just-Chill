package com.emm.justchill.feature.loan.editor

internal fun LoanOrPaymentWriteFailure.message(record: String): String = when (this) {
    LoanOrPaymentWriteFailure.NotSaved -> "No se guardó. Prueba otra vez"

    LoanOrPaymentWriteFailure.ChangedMeanwhile ->
        "Algo cambió mientras editabas $record y no se guardó. Revisa y prueba otra vez"

    LoanOrPaymentWriteFailure.DayAhead -> "Ese día aún no llega. Elige otro"

    LoanOrPaymentWriteFailure.NotDeleted -> "No se borró. Prueba otra vez"
}
