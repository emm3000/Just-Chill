package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.LoanDirection

internal const val NOTHING_NOTED: String = "Ya no hay deudas anotadas aquí."

internal fun LoanDirection.nothingOwedWords(): String = when (this) {
    LoanDirection.Lent -> "No te debe nada"
    LoanDirection.Borrowed -> "No le debes nada"
}
