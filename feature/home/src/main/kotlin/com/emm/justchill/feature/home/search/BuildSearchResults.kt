package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.FoundTransactions
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.transaction.toUi
import com.emm.justchill.feature.home.DayTransactionUi
import com.emm.justchill.feature.home.accountUnlessUnknown
import com.emm.justchill.feature.home.dayTitle
import com.emm.justchill.feature.home.toDayTransactionUi
import kotlinx.datetime.LocalDate

internal fun buildSearchResults(asked: TransactionFilter, found: FoundTransactions, today: LocalDate): SearchResults {
    val cutMonth: YearMonth? = found.newestLeftOutOn?.let(YearMonth::of)
    val isCategoryKnown: Boolean = asked.categoryIds.size == 1

    return SearchResults(
        asked = asked,
        totals = found.newest.totals(),
        months = found.newest
            .groupBy { transaction: TransactionWithCategory -> YearMonth.of(transaction.occurredAt.date) }
            .map { (month: YearMonth, transactions: List<TransactionWithCategory>) ->
                val totals: FoundTotals = transactions.totals()
                val firstDayCounted: LocalDate? =
                    transactions.last().occurredAt.date.takeIf { month == cutMonth }

                FoundMonthUi(
                    month = month,
                    title = foundMonthTitle(month, YearMonth.of(today), totals.count, firstDayCounted),
                    totals = totals,
                    transactions = transactions.map { transaction: TransactionWithCategory ->
                        transaction.toFoundTransactionUi(today, isCategoryKnown)
                    },
                )
            },
        isSomethingLeftOut = found.newestLeftOutOn != null,
    )
}

private fun TransactionWithCategory.toFoundTransactionUi(
    today: LocalDate,
    isCategoryKnown: Boolean,
): DayTransactionUi = toDayTransactionUi(
    detail = listOf(
        dayTitle(occurredAt.date, today),
        toUi().categoryUnlessTitle.takeUnless { isCategoryKnown },
        accountUnlessUnknown,
    ),
)
