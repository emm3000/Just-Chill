package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType

internal const val OUTSIDE_THE_PAD: String = "the pad never asks for this"

internal class PadStats(private val lastUsedAccountId: AccountId?, private val failure: DomainException?) :
    TransactionStatsRepository {

    override suspend fun lastUsedAccountId(): AccountId? {
        if (failure != null) throw failure
        return lastUsedAccountId
    }

    override suspend fun topUsedCategoryIds(
        type: TransactionType,
        startInclusive: String,
        limit: Int,
    ): List<CategoryId> = error(OUTSIDE_THE_PAD)
}
