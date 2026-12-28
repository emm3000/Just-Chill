package com.emm.justchill.core.domain.split

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

internal val lunchTime: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 20, 13, 45)

internal val lunch: Transaction = Transaction(
    transactionId = TransactionId("lunch"),
    type = TransactionType.Spend,
    amount = Money(8_000L),
    description = "Almuerzo",
    occurredAt = lunchTime,
    accountId = AccountId("yape"),
    categoryId = CategoryId("food"),
)

internal fun splitOf(
    cents: Long,
    vararg people: SplitPerson,
    type: TransactionType = TransactionType.Spend,
): SpendSplit = SpendSplit(
    spend = lunch.copy(amount = Money(cents), type = type),
    categoryName = "Comida",
    people = people.toList(),
)

internal fun peopleNamed(vararg names: String): Array<SplitPerson> =
    names.map { name: String -> SplitPerson(name) }.toTypedArray()
