package com.emm.justchill.feature.transaction

import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
data class TakenBackMovement(
    val transactionId: String,
    val type: TransactionType,
    val cents: Long,
    val accountId: String,
    val occurredAt: LocalDateTime,
    val note: String,
)
