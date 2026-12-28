package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId

interface TransactionStatsRepository {

    suspend fun topUsedCategoryIds(type: TransactionType, startInclusive: String, limit: Int): List<CategoryId>

    suspend fun topUsedCombos(type: TransactionType, startInclusive: String, limit: Int): List<FrequentCombo>

    suspend fun comboOccurrences(type: TransactionType, startInclusive: String): List<ComboOccurrence>

    suspend fun lastUsedAccountId(): AccountId?
}
