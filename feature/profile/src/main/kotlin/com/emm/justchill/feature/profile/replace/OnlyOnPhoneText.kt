package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.preview.OnlyOnPhone
import com.emm.justchill.core.presentation.format.wholeSolesFormatted
import com.emm.justchill.feature.profile.phrase.CountedThing
import com.emm.justchill.feature.profile.phrase.DEBTS
import com.emm.justchill.feature.profile.phrase.MOVEMENTS
import com.emm.justchill.feature.profile.phrase.accountNamesLine
import com.emm.justchill.feature.profile.phrase.countClauses

private val PAYMENTS: CountedThing = CountedThing("abono", "abonos")
private val PAYMENTS_OF_OTHER_DEBTS: CountedThing = CountedThing("abono de otra deuda", "abonos de otras deudas")

internal fun OnlyOnPhone.namedLines(): List<String> = listOfNotNull(
    limitLine(),
    namesLine("Cuenta", "Cuentas", accountsMadeByHand.map(Account::name)),
    namesLine("Categoría", "Categorías", categoriesMadeByHand.map(Category::name)),
)

internal fun OnlyOnPhone.hasCounts(): Boolean = countedClauses().isNotEmpty()

internal fun OnlyOnPhone.countedClauses(): List<String> = countClauses(
    movements to MOVEMENTS,
    debts to DEBTS,
    paymentsOfDebtsThatStay to if (debts > 0) PAYMENTS_OF_OTHER_DEBTS else PAYMENTS,
)

private fun OnlyOnPhone.limitLine(): String? {
    val inForce: Money? = limitInForce
    return when {
        inForce != null && monthsThatSetLimit > 1 -> "Límite del mes: ${inForce.wholeSolesFormatted()}, y los de antes"
        inForce != null -> "Límite del mes: ${inForce.wholeSolesFormatted()}"
        monthsThatSetLimit > 0 -> "Límite del mes: el que pusiste antes"
        else -> null
    }
}

private fun namesLine(singular: String, plural: String, names: List<String>): String? = when (names.size) {
    0 -> null
    1 -> "$singular: ${names.single()}"
    else -> "$plural: ${accountNamesLine(names)}"
}
