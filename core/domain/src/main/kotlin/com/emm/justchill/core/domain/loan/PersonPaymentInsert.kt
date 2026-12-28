package com.emm.justchill.core.domain.loan

import kotlinx.datetime.LocalDateTime

data class PersonPaymentInsert(
    val payment: PersonPayment,
    val method: PaymentMethod,
    val paidAt: LocalDateTime,
    val note: String,
)
