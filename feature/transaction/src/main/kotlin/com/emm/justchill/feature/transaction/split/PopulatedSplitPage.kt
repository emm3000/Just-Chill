package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDateTime

internal fun populatedSplitPage(): SplitSpendPage.Splitting = SplitSpendPage.Splitting(
    spend = Transaction(
        transactionId = TransactionId("dinner"),
        type = TransactionType.Spend,
        amount = Money(cents = 4_500L),
        description = "Pollería",
        occurredAt = LocalDateTime.parse("2026-12-26T20:45:00"),
        accountId = AccountId("yape"),
        categoryId = null,
    ),
    accountName = "Yape",
    categoryName = null,
    knownPeople = listOf("Ana Torres", "Luis", "Juan", "Rosa"),
    people = listOf(SplitPerson("Ana Torres", customShare = Money(cents = 2_000L)), SplitPerson("Luis")),
)
