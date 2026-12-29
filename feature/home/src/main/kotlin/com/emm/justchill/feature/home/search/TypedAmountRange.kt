package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.withAmountRange
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.amount.toTypedAmount
import com.emm.justchill.core.presentation.amount.typedAmountOrNull

data class TypedAmountRange(val smallest: TypedAmount = TypedAmount(), val largest: TypedAmount = TypedAmount()) {

    val isEmpty: Boolean
        get() = smallest.text.isEmpty() && largest.text.isEmpty()

    fun withSmallest(text: String): TypedAmountRange = copy(smallest = typedAmountOrNull(text) ?: smallest)

    fun withLargest(text: String): TypedAmountRange = copy(largest = typedAmountOrNull(text) ?: largest)
}

internal fun canBeAmount(from: String, to: String): Boolean {
    val addsOnlySpaces: Boolean = to.length > from.length && to.trim() == from.trim()
    return !addsOnlySpaces && typedAmountOrNull(to) != null
}

internal fun TransactionFilter.toTypedAmountRange(): TypedAmountRange = TypedAmountRange(
    smallest = minAmount?.toTypedAmount() ?: TypedAmount(),
    largest = maxAmount?.let { amount: Money -> amount.toTypedEnd() } ?: TypedAmount(),
)

internal fun TransactionFilter.within(range: TypedAmountRange): TransactionFilter {
    val ordered: TransactionFilter =
        withAmountRange(minAmount = range.smallest.moneyOrNull(), maxAmount = range.largest.moneyOrNull())
    return if (ordered.minAmount == Money.Zero) ordered.copy(minAmount = null) else ordered
}

private fun Money.toTypedEnd(): TypedAmount = if (this == Money.Zero) TypedAmount("0") else toTypedAmount()

private fun TypedAmount.moneyOrNull(): Money? = money.takeUnless { text.isEmpty() }
