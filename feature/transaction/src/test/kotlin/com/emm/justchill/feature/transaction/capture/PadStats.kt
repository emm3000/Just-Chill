package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository

internal const val OUTSIDE_THE_PAD: String = "the pad never asks for this"

internal class PadStats(private val lastUsedAccountId: AccountId?, private val failure: DomainException?) :
    TransactionStatsRepository {

    override suspend fun lastUsedAccountId(): AccountId? {
        if (failure != null) throw failure
        return lastUsedAccountId
    }
}
