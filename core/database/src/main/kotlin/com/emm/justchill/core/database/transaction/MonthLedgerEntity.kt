package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.toOccurredAtOrNull
import com.emm.justchill.core.domain.transaction.MonthLedger
import kotlinx.datetime.LocalDateTime

data class MonthLedgerEntity(
    val firstOccurredAt: String?,
    val lastOccurredAt: String?,
    val monthAndMonthBefore: List<TransactionWithCategoryEntity>,
)

internal fun MonthLedgerEntity.toDomain(): MonthLedger {
    val first: LocalDateTime? = firstOccurredAt?.toOccurredAtOrNull()
    val last: LocalDateTime? = lastOccurredAt?.toOccurredAtOrNull()
    if (first == null || last == null) return MonthLedger.Empty

    return MonthLedger.Noted(
        firstDay = first.date,
        lastDay = last.date,
        monthAndMonthBefore = monthAndMonthBefore.toDomain(),
    )
}
