package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.TopUsedCombos
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionType

class TransactionStatsLocalDataSource(private val ledger: LedgerDatabase) {

    suspend fun topUsedCategoryIds(type: TransactionType, startInclusive: String, limit: Long): List<CategoryId> =
        ledger.onIo {
            transactionsQueries.topUsedCategoryIds(
                type = type.name,
                startInclusive = startInclusive,
                limit = limit,
            ).executeAsList().filterNotNull().map(::CategoryId)
        }

    suspend fun topUsedCombos(type: TransactionType, startInclusive: String, limit: Long): List<FrequentCombo> =
        ledger.onIo {
            transactionsQueries.topUsedCombos(
                type = type.name,
                startInclusive = startInclusive,
                limit = limit,
            ).executeAsList().mapNotNull(TopUsedCombos::toDomainOrNull)
        }

    suspend fun lastUsedAccountId(): AccountId? = ledger.onIo {
        transactionsQueries.lastUsedAccountId().executeAsOneOrNull()?.let(::AccountId)
    }
}
