package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.transaction.Catalog
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

internal fun savedMovement(
    type: TransactionType,
    categories: Map<CategoryType, List<SelectableCategory>> = emptyMap(),
): EditTransactionUiState {
    val account: Account = Account(AccountId("yape"), "Yape")
    val stored: Transaction = Transaction(
        transactionId = TransactionId("tx-1"),
        type = type,
        amount = Money(8_000L),
        description = "Almuerzo",
        occurredAt = LocalDateTime(2026, Month.DECEMBER, 26, 13, 45),
        accountId = account.accountId,
        categoryId = null,
    )
    return EditTransactionUiState(
        date = stored.occurredAt.date,
        today = LocalDate(2026, Month.DECEMBER, 27),
        original = stored,
        amount = "8000",
        description = stored.description,
        transactionType = type,
        catalog = Catalog.Loaded(accounts = listOf(account), categories = categories),
        accountId = account.accountId,
    )
}
