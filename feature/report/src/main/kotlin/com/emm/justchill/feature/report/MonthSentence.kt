package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.monthLabel

internal fun monthSentence(state: ReportUiState): String {
    val month: String = state.month.monthLabel().lowercase()
    return when {
        state.isMonthEmpty -> "No tienes movimientos en $month."
        state.isEmpty -> "No tienes ${state.selectedType.pluralNoun()} en $month."
        else -> "${state.selectedType.pastVerb()} ${state.totalFormatted}${comparisonClause(state)}."
    }
}

private fun comparisonClause(state: ReportUiState): String {
    val difference: String = state.comparisonExactFormatted ?: return " en ${state.month.monthLabel().lowercase()}"
    val previousMonth: String = state.month.previous().monthLabel().lowercase()
    return when (state.comparisonDirectionUp) {
        true -> ", $difference más que en $previousMonth"
        false -> ", $difference menos que en $previousMonth"
        null -> ", lo mismo que en $previousMonth"
    }
}

private fun TransactionType.pastVerb(): String = when (this) {
    TransactionType.Income -> "Recibiste"
    TransactionType.Spend -> "Gastaste"
}

private fun TransactionType.pluralNoun(): String = when (this) {
    TransactionType.Income -> "ingresos"
    TransactionType.Spend -> "gastos"
}
