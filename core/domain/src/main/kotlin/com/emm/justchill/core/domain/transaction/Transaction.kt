package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import kotlinx.datetime.LocalDateTime

data class Transaction(
    val transactionId: TransactionId,
    override val type: TransactionType,
    override val amount: Money,
    val description: String,
    override val occurredAt: LocalDateTime,
    val accountId: AccountId,
    val categoryId: CategoryId?,
) : DatedAmount {

    companion object {

        val Empty = Transaction(
            transactionId = TransactionId(""),
            type = TransactionType.Income,
            amount = Money.Zero,
            description = "",
            occurredAt = LocalDateTime(1970, 1, 1, 0, 0),
            accountId = AccountId(""),
            categoryId = null,
        )
    }
}
