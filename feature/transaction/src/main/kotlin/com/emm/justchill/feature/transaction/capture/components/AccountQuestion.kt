package com.emm.justchill.feature.transaction.capture.components

import com.emm.justchill.core.domain.transaction.TransactionType

internal val TransactionType.accountQuestion: String
    get() = when (this) {
        TransactionType.Spend -> "¿Con qué pagaste?"
        TransactionType.Income -> "¿Dónde entró?"
    }
