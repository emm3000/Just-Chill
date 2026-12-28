package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.balanceFormatted

internal val TransactionType.deleteLabel: String
    get() = when (this) {
        TransactionType.Spend -> "Borrar gasto"
        TransactionType.Income -> "Borrar ingreso"
    }

internal val TransactionType.editedCategoryQuestion: String
    get() = when (this) {
        TransactionType.Spend -> "¿En qué fue?"
        TransactionType.Income -> "¿De dónde vino?"
    }

internal val TransactionType.whatLeavingLoses: String
    get() = when (this) {
        TransactionType.Spend -> "Se pierde lo que cambiaste en este gasto."
        TransactionType.Income -> "Se pierde lo que cambiaste en este ingreso."
    }

internal val MovementWriteFailure.message: String
    get() = when (this) {
        MovementWriteFailure.NotSaved -> "No se guardó. Prueba otra vez"
        MovementWriteFailure.NotReadAgain -> "No pudimos leer el movimiento y no se guardó. Prueba otra vez"
        MovementWriteFailure.DayAhead -> "Ese día aún no llega. Elige otro"
        MovementWriteFailure.NotDeleted -> "No se borró. Prueba otra vez"
    }

internal fun DeletedMovement.notice(): String {
    val name: String? = note.trim().ifEmpty { categoryName }
    val withoutName: String = when (type) {
        TransactionType.Spend -> "un gasto de"
        TransactionType.Income -> "un ingreso de"
    }
    return "Borraste ${if (name == null) withoutName else "$name,"} ${amount.balanceFormatted()}"
}
