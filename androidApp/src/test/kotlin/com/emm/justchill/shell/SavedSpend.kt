package com.emm.justchill.shell

import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

internal fun AppHostRule.saveASpend(month: Month = Month.AUGUST): Unit = runBlocking {
    val account = AccountUpsert(AccountId("yape"), "Yape")
    get<AccountRepository>().create(account)
    get<TransactionRepository>().create(
        TransactionId("menu"),
        TransactionInsert(
            type = TransactionType.Spend,
            amount = Money(1_800L),
            description = "Menú",
            categoryId = null,
            occurredAt = LocalDateTime(2026, month, 10, 13, 0),
            accountId = account.accountId,
        ),
    )
}
