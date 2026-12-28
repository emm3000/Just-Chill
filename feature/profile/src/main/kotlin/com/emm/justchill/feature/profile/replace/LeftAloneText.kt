package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.preview.LeftAlone
import com.emm.justchill.feature.profile.phrase.countClause
import com.emm.justchill.feature.profile.phrase.joinedClauses

internal class LeftAloneText(val title: String, val detail: String)

internal fun LeftAlone.toText(): LeftAloneText? {
    val hasLimit: Boolean = monthsThatSetLimit > 0
    val staying: List<String> = listOfNotNull(debtsClause(), "tu límite del mes".takeIf { hasLimit })
    val title: String = when {
        staying.isEmpty() -> return null
        lentDebts > 0 -> "Esa copia es de antes de que pudieras anotar deudas"
        borrowedDebts > 0 -> "Esa copia es de antes de que pudieras anotar lo que debes"
        else -> "Esa copia es de antes de que pudieras poner un límite"
    }
    val isOneThing: Boolean = staying.size == 1 && lentDebts + borrowedDebts <= 1
    val ending: String = if (isOneThing) "se queda como está" else "se quedan como están"
    return LeftAloneText(title, "${joinedClauses(staying).replaceFirstChar(Char::uppercaseChar)} $ending.")
}

private fun LeftAlone.debtsClause(): String? = when {
    lentDebts + borrowedDebts == 0 -> null
    lentDebts == 0 -> yours(borrowedDebts, "deuda por pagar", "deudas por pagar")
    else -> yours(lentDebts + borrowedDebts, "deuda", "deudas")
}

private fun yours(count: Int, singular: String, plural: String): String =
    if (count == 1) "tu $singular" else "tus ${countClause(count, singular, plural)}"
