package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.CountPerCategory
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

fun Transactions.asEntity() = TransactionEntity(
    transactionId = transactionId,
    type = type,
    amount = amount,
    description = description,
    occurredAt = occurredAt,
    categoryId = categoryId,
    accountId = accountId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun List<Transactions>.asEntity() = map(Transactions::asEntity)

fun TransactionEntity.asExternalModelOrNull(): Transaction? {
    val parsedType = enumValueOrNull<TransactionType>(type)
    val parsedOccurredAt = occurredAt.toOccurredAtOrNull()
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

fun List<TransactionEntity>.asExternalModel() = mapNotNull(TransactionEntity::asExternalModelOrNull)

fun LiveTotals.asEntity() = TransactionTotalsEntity(balance = balance, movementCount = movementCount)

fun TransactionTotalsEntity.toDomain() = TransactionTotals(
    balance = Money(cents = balance),
    movementCount = movementCount,
)

fun CountPerCategory.asEntity() = CategoryUsageCountEntity(categoryId = categoryId, usageCount = usageCount)

fun List<CategoryUsageCountEntity>.toDomain(): Map<CategoryId, Int> =
    associate { CategoryId(it.categoryId) to it.usageCount.toInt() }
