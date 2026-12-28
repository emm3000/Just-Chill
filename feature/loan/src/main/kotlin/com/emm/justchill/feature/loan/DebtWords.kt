package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.balanceFormatted

internal fun LoanDirection.saveWords(amount: Money, personName: String): String =
    "Guardar ${debtWords(amount, personName)}"

internal fun LoanDirection.debtWords(amount: Money, personName: String): String = when (this) {
    LoanDirection.Lent -> "${amount.balanceFormatted()} que le prestaste a $personName"
    LoanDirection.Borrowed -> "${amount.balanceFormatted()} que te prestó $personName"
}
