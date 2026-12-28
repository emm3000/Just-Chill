package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

private val NOON: LocalTime = LocalTime(12, 0)

internal fun spend(date: LocalDate, cents: Long): Transaction = transaction(TransactionType.Spend, date, cents)

internal fun income(date: LocalDate, cents: Long): Transaction = transaction(TransactionType.Income, date, cents)

private fun transaction(type: TransactionType, date: LocalDate, cents: Long): Transaction = Transaction(
    transactionId = TransactionId("$type-$date-$cents"),
    type = type,
    amount = Money(cents),
    description = "",
    occurredAt = LocalDateTime(date, NOON),
    accountId = AccountId("cash"),
    categoryId = null,
)
