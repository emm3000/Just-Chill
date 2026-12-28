package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime

internal fun movement(
    type: TransactionType,
    date: LocalDate,
    cents: Long,
    category: Category?,
    account: Account,
): TransactionWithCategory = TransactionWithCategory(
    transactionId = TransactionId("$date-$cents"),
    type = type,
    amount = Money(cents),
    description = "",
    occurredAt = date.atTime(LocalTime(13, 0)),
    accountId = account.accountId,
    accountName = account.name,
    category = category,
)
