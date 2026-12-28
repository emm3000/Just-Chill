package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.presentation.format.titlecaseFirstChar
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus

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

internal fun LocalDate.writtenDay(today: LocalDate): String {
    val weekday: String = SpanishDateFormat.fullWeekday(dayOfWeek.isoDayNumber).titlecaseFirstChar()
    val dayAndMonth: String = "$weekday $day de ${SpanishDateFormat.fullMonth(month)}"
    return when {
        this == today -> "Hoy"
        this == today.minus(1, DateTimeUnit.DAY) -> "Ayer"
        year == today.year -> dayAndMonth
        else -> "$dayAndMonth de $year"
    }
}

internal fun DeletedMovement.notice(): String {
    val name: String? = note.trim().ifEmpty { categoryName }
    val withoutName: String = when (type) {
        TransactionType.Spend -> "un gasto de"
        TransactionType.Income -> "un ingreso de"
    }
    return "Borraste ${if (name == null) withoutName else "$name,"} ${amount.balanceFormatted()}"
}
