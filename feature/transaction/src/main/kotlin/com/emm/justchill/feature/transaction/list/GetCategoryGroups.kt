package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

class GetCategoryGroups(private val grouping: CoroutineDispatcher) {

    suspend operator fun invoke(transactions: List<TransactionWithCategory>, today: LocalDate): List<CategoryGroup> =
        withContext(grouping) { transactions.toCategoryGroups(today) }
}
