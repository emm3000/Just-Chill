package com.emm.justchill.feature.loan.personchooser

import com.emm.justchill.core.domain.loan.LoanDirection

internal val LoanDirection.personQuestion: String
    get() = when (this) {
        LoanDirection.Lent -> "¿A quién le prestaste?"
        LoanDirection.Borrowed -> "¿Quién te prestó?"
    }
