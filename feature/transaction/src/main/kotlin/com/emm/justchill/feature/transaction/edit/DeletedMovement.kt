package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.transaction.TransactionType

data class DeletedMovement(
    val type: TransactionType,
    val note: String,
    val categoryName: String?,
    val amount: Money,
    val undo: Undo,
)
