package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.Transaction
import kotlinx.datetime.LocalDate

data class MovementEdits(
    val amount: Money? = null,
    val category: CategoryEdit? = null,
    val accountId: AccountId? = null,
    val date: LocalDate? = null,
    val note: String? = null,
)

internal fun MovementEdits.apartFrom(stored: Transaction): MovementEdits = MovementEdits(
    amount = amount.takeUnless { it == stored.amount },
    category = category.takeUnless { it?.isAlreadyIn(stored) == true },
    accountId = accountId.takeUnless { it == stored.accountId },
    date = date.takeUnless { it == stored.occurredAt.date },
    note = note.takeUnless { it == stored.description },
)

private fun CategoryEdit.isAlreadyIn(stored: Transaction): Boolean = when (this) {
    is CategoryEdit.Picked -> category.categoryId == stored.categoryId
    is CategoryEdit.Removed -> stored.categoryId == null && type == stored.type
}
