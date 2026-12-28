package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory

data class FoundTotals(val count: Int, val spend: Money?, val income: Money?)

internal fun List<TransactionWithCategory>.totals(): FoundTotals = FoundTotals(
    count = size,
    spend = sumOrNull(TransactionType.Spend),
    income = sumOrNull(TransactionType.Income),
)

private fun List<TransactionWithCategory>.sumOrNull(type: TransactionType): Money? =
    filter { transaction: TransactionWithCategory -> transaction.type == type }
        .map(TransactionWithCategory::amount)
        .reduceOrNull(Money::plus)
