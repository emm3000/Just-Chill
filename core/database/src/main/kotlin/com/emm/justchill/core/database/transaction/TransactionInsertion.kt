package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.TransactionsQueries
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.transaction.TransactionInsert

internal fun TransactionsQueries.insert(transactionId: String, movement: TransactionInsert, now: Long) {
    insert(
        transactionId = transactionId,
        type = movement.type.name,
        amount = movement.amount.cents,
        description = movement.description,
        occurredAt = movement.occurredAt.toOccurredAtText(),
        categoryId = movement.categoryId?.value,
        accountId = movement.accountId.value,
        createdAt = now,
        updatedAt = now,
    )
}
