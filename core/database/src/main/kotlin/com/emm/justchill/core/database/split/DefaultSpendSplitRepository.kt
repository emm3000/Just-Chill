package com.emm.justchill.core.database.split

import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.split.SpendSplitRepository
import com.emm.justchill.core.domain.transaction.Transaction

class DefaultSpendSplitRepository(private val localDataSource: SpendSplitLocalDataSource) : SpendSplitRepository {

    override suspend fun split(spend: Transaction, ownShare: Money, loans: List<Loan>): Unit = safeDbWrite {
        localDataSource.split(spend, ownShare, loans)
    }
}
