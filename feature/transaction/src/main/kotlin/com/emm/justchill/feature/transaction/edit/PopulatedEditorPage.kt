package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.presentation.category.SelectableCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

internal val previewToday: LocalDate = LocalDate.parse("2026-12-27")

private val previewFood: SelectableCategory =
    SelectableCategory(CategoryId("food"), "Comida", CategoryIcon.Food.id, CategoryType.Spend, "orange")

private val previewSalary: SelectableCategory =
    SelectableCategory(CategoryId("salary"), "Sueldo", CategoryIcon.Wallet.id, CategoryType.Income, "green")

internal fun populatedEditorPage(): EditTransactionPage.Editing = EditTransactionPage.Editing(
    stored = Transaction(
        transactionId = TransactionId("lunch"),
        type = TransactionType.Spend,
        amount = Money(cents = 1_800L),
        description = "Almuerzo",
        occurredAt = LocalDateTime.parse("2026-12-05T13:45:00"),
        accountId = AccountId("yape"),
        categoryId = previewFood.categoryId,
    ),
    accounts = listOf(Account(accountId = AccountId("yape"), name = "Yape", type = AccountType.Wallet)),
    categories = listOf(previewFood, previewSalary),
)
