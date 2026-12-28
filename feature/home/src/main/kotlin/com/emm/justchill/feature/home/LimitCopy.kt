package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.wholeSolesFormatted

internal fun LineReference.Limit.nameOnTheLine(): String = "Límite ${amount.wholeSolesFormatted()}"

internal fun MonthAnswer.limitSentence(limit: LineReference.Limit): String = when {
    isClosed -> comparisonWith(limit)
    limit.isFirstDayOfLedger && !limit.isOver -> sinceToday()
    limit.perDay == null -> "Gastaste ${spend.inSoles()} de ${limit.amount.wholeSolesFormatted()}"
    today == month.dates().last() -> "Para hoy, el último día del mes"
    else -> "${limit.perDay.inSoles()} por día hasta el ${month.dates().last().day}"
}

internal fun MonthAnswer.spokenLimit(limit: LineReference.Limit): String {
    if (isClosed) return ", ${comparisonWith(limit, same = "lo mismo")}"
    val whatIsLeft: String = if (limit.isOver) "te pasaste" else "te quedan"
    return ". Tu límite es ${limit.amount.wholeSolesFormatted()} y $whatIsLeft ${limit.distance.inSoles()}"
}

private fun comparisonWith(limit: LineReference.Limit, same: String = "Lo mismo"): String {
    val difference: Money = -limit.left
    return difference.asDifferenceWith(reference = "tu límite de ${limit.amount.wholeSolesFormatted()}", same = same)
}
