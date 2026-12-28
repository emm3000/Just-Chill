package com.emm.justchill.feature.home

import com.emm.justchill.core.presentation.format.SpanishDateFormat

internal fun MonthAnswer.emptyMonthTitle(): String {
    val name: String = SpanishDateFormat.fullMonth(month.month)
    return if (isClosed) "No anotaste nada en $name" else "Aún no hay nada en $name"
}

internal fun MonthAnswer.emptyMonthHint(): String = if (isClosed) {
    "Elige otro mes para ver tus gastos día por día."
} else {
    "Lo que anotes este mes aparecerá aquí, día por día."
}
