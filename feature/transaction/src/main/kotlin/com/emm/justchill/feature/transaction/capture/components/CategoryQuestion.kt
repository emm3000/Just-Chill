package com.emm.justchill.feature.transaction.capture.components

import com.emm.justchill.core.domain.transaction.TransactionType

internal val TransactionType.categoryQuestion: String
    get() = when (this) {
        TransactionType.Spend -> "¿En qué?"
        TransactionType.Income -> "¿De dónde vino?"
    }

internal val TransactionType.savingCategoryQuestion: String get() = "$categoryQuestion Toca y queda guardado"
