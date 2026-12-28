package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanDirection

internal fun LoanDirection.settledWords(): String = when (this) {
    LoanDirection.Lent -> "Terminó de pagarte"
    LoanDirection.Borrowed -> "Terminaste de pagarle"
}
