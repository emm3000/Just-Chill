package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.ComboOccurrences
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.TopUsedCombos
import com.emm.justchill.core.domain.report.CategoryAmount
import com.emm.justchill.core.domain.report.MonthCategoryAmounts
import com.emm.justchill.core.domain.report.MonthlySectionStats
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.MonthRange
import com.emm.justchill.core.domain.transaction.ComboOccurrence
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionType

class TransactionStatsLocalDataSource(private val ledger: LedgerDatabase) {

    suspend fun monthlyAmountByCategory(
        type: TransactionType,
        startInclusive: String,
        endExclusive: String,
    ): List<CategoryAmount> = ledger.onIo {
        transactionsQueries.monthlyAmountByCategory(
            type = type.name,
            startInclusive = startInclusive,
            endExclusive = endExclusive,
        ).executeAsList().map { it.asEntity().toDomain() }
    }

    suspend fun monthlyAmountByCategoryForRanges(ranges: List<MonthRange>): List<MonthCategoryAmounts> = ledger.onIo {
        transactionsQueries.transactionWithResult {
            ranges.map { range ->
                transactionsQueries.monthlyAmountByCategoryAndType(
                    startInclusive = range.startInclusive,
                    endExclusive = range.endExclusive,
                ).executeAsList().map { it.asEntity() }.toMonthCategoryAmounts()
            }
        }
    }

    suspend fun monthlyStats(type: TransactionType, startInclusive: String, endExclusive: String): MonthlySectionStats =
        ledger.onIo {
            transactionsQueries.monthlyStats(
                type = type.name,
                startInclusive = startInclusive,
                endExclusive = endExclusive,
            ).executeAsOne().toDomain()
        }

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

    suspend fun comboOccurrences(type: TransactionType, startInclusive: String): List<ComboOccurrence> = ledger.onIo {
        transactionsQueries.comboOccurrences(
            type = type.name,
            startInclusive = startInclusive,
        ).executeAsList().mapNotNull(ComboOccurrences::toDomainOrNull)
    }
}
