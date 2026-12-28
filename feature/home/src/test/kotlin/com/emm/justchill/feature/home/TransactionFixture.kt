package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

private val NOON: LocalTime = LocalTime(12, 0)

internal val foodCategory: Category = Category(
    categoryId = CategoryId("food"),
    name = "Comida",
    icon = "food",
    color = "orange",
    categoryType = CategoryType.Spend,
)

internal val salaryCategory: Category = Category(
    categoryId = CategoryId("salary"),
    name = "Sueldo",
    icon = "salary",
    color = "green",
    categoryType = CategoryType.Income,
)

internal fun spend(date: LocalDate, cents: Long): TransactionWithCategory =
    transaction(TransactionType.Spend, date, cents, foodCategory)

internal fun income(date: LocalDate, cents: Long): TransactionWithCategory =
    transaction(TransactionType.Income, date, cents, salaryCategory)

private fun transaction(
    type: TransactionType,
    date: LocalDate,
    cents: Long,
    category: Category,
): TransactionWithCategory = TransactionWithCategory(
    transactionId = TransactionId("$type-$date-$cents"),
    type = type,
    amount = Money(cents),
    description = "",
    occurredAt = LocalDateTime(date, NOON),
    accountId = AccountId("cash"),
    accountName = "Efectivo",
    category = category,
)
