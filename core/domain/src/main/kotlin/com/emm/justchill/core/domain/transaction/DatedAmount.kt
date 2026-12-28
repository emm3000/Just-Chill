package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDateTime

interface DatedAmount {
    val type: TransactionType
    val amount: Money
    val occurredAt: LocalDateTime
}
