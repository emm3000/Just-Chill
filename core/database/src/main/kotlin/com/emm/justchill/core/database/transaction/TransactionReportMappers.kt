package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.ComboOccurrences
import com.emm.justchill.core.database.MonthlyAmountByCategory
import com.emm.justchill.core.database.MonthlyAmountByCategoryAndType
import com.emm.justchill.core.database.MonthlyStats
import com.emm.justchill.core.database.TopUsedCombos
import com.emm.justchill.core.database.shared.enumValueOrNull
import com.emm.justchill.core.domain.report.CategoryAmount
import com.emm.justchill.core.domain.report.MonthCategoryAmounts
import com.emm.justchill.core.domain.report.MonthlySectionStats
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.ComboOccurrence
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionType

fun MonthlyAmountByCategory.asEntity() = MonthlyAmountByCategoryEntity(
    categoryId = categoryId,
    categoryName = categoryName,
    categoryColor = categoryColor,
    totalAmount = totalAmount,
)

fun MonthlyAmountByCategoryEntity.toDomain() = CategoryAmount(
    categoryId = categoryId?.let(::CategoryId),
    categoryName = categoryName,
    categoryColor = categoryColor,
    amount = Money(cents = totalAmount),
)

fun MonthlyAmountByCategoryAndType.asEntity() = MonthlyAmountByTypeEntity(
    type = type,
    categoryId = categoryId,
    categoryName = categoryName,
    categoryColor = categoryColor,
    totalAmount = totalAmount,
)

fun MonthlyAmountByTypeEntity.toDomain() = CategoryAmount(
    categoryId = categoryId?.let(::CategoryId),
    categoryName = categoryName,
    categoryColor = categoryColor,
    amount = Money(cents = totalAmount),
)

fun List<MonthlyAmountByTypeEntity>.toMonthCategoryAmounts(): MonthCategoryAmounts {
    val byType: Map<TransactionType, List<CategoryAmount>> = groupBy { enumValueOrNull<TransactionType>(it.type) }
        .mapNotNull { (type, rows) -> type?.let { it to rows.map(MonthlyAmountByTypeEntity::toDomain) } }
        .toMap()
    return MonthCategoryAmounts(
        income = byType[TransactionType.Income].orEmpty(),
        expense = byType[TransactionType.Spend].orEmpty(),
    )
}

fun MonthlyStats.toDomain() = MonthlySectionStats(
    movementCount = movementCount.toInt(),
    averageAmount = if (movementCount == 0L) Money.Zero else Money(totalAmount / movementCount),
)

fun TopUsedCombos.toDomainOrNull(): FrequentCombo? {
    val parsedType: TransactionType = enumValueOrNull<TransactionType>(type) ?: return null
    return FrequentCombo(accountId = AccountId(accountId), categoryId = CategoryId(categoryId), type = parsedType)
}

fun ComboOccurrences.toDomainOrNull(): ComboOccurrence? {
    val parsedType: TransactionType = enumValueOrNull<TransactionType>(type) ?: return null
    return ComboOccurrence(
        accountId = AccountId(accountId),
        categoryId = CategoryId(categoryId),
        type = parsedType,
        amount = Money(amount),
        occurredAt = occurredAt,
    )
}
