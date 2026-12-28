package com.emm.justchill.feature.home.limitpad

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.wholeSolesFormatted

internal const val LIMIT_QUESTION: String = "¿Cuánto quieres gastar al mes?"

private val smallestLimit: Money = Money(100L)

internal fun LimitRead.Answered.hint(): String? = when {
    spentMonthBefore != Money.Zero ->
        "En ${month.previous().inSentence()} gastaste ${formatNeutral(spentMonthBefore.format())}."

    limit == null -> "Si no sabes cuánto, sigue sin límite: el próximo mes ya verás cuánto gastas."

    else -> null
}

internal fun LimitRead.Answered.note(attempt: LimitAttempt): String = when (attempt) {
    LimitAttempt.None, is LimitAttempt.Running -> whatItDoes()
    LimitAttempt.Refused -> "El límite empieza en ${smallestLimit.wholeSolesFormatted()}. ${wayWithoutLimit()}"
    is LimitAttempt.Failed -> attempt.change.failureText()
}

private fun LimitRead.Answered.whatItDoes(): String = if (limit == null) {
    "No bloquea nada ni te manda avisos."
} else {
    "Vale desde ${month.inSentence()}. Los meses de antes no cambian."
}

private fun LimitRead.Answered.wayWithoutLimit(): String =
    if (limit == null) "Si no quieres uno, sigue sin límite." else "Si ya no quieres uno, quítalo."

private fun LimitChange.failureText(): String = when (this) {
    LimitChange.Set -> "No se guardó. Prueba otra vez."
    LimitChange.Remove -> "No se quitó. Prueba otra vez."
}

private fun YearMonth.inSentence(): String = SpanishDateFormat.fullMonth(month)
