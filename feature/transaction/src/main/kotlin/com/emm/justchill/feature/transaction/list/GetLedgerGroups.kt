package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

class GetLedgerGroups(private val grouping: CoroutineDispatcher) {

    suspend operator fun invoke(
        transactions: List<TransactionWithCategory>,
        today: LocalDate,
        view: LedgerView,
    ): LedgerGroups? = when (view) {
        LedgerView.List -> null

        LedgerView.Categories -> withContext(grouping) {
            LedgerGroups.ByCategory(transactions.toCategoryGroups(today))
        }

        LedgerView.Days -> withContext(grouping) { LedgerGroups.ByDay(transactions.toCalendarMonths(today)) }
    }
}
