package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.PaymentMethod
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
data class TakenBackPayment(
    val paymentId: String,
    val cents: Long,
    val method: PaymentMethod,
    val paidAt: LocalDateTime,
    val note: String,
)
