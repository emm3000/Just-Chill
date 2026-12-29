package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.LiveTotals
import com.emm.justchill.core.database.Transactions
import com.emm.justchill.core.database.shared.enumValueOrNull
import com.emm.justchill.core.database.shared.toOccurredAtOrNull
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDateTime

fun Transactions.asExternalModelOrNull(): Transaction? {
    val parsedType: TransactionType? = enumValueOrNull<TransactionType>(type)
    val parsedOccurredAt: LocalDateTime? = occurredAt.toOccurredAtOrNull()
    return if (parsedType == null || parsedOccurredAt == null) {
        null
    } else {
        Transaction(
            transactionId = TransactionId(transactionId),
            type = parsedType,
            amount = Money(cents = amount),
            description = description,
            occurredAt = parsedOccurredAt,
            categoryId = categoryId?.let(::CategoryId),
            accountId = AccountId(accountId),
        )
    }
}

fun List<Transactions>.asExternalModel(): List<Transaction> = mapNotNull(Transactions::asExternalModelOrNull)

fun LiveTotals.toDomain(): TransactionTotals = TransactionTotals(
    balance = Money(cents = balance),
    movementCount = movementCount,
)
