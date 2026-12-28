package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.split.SpendSplitRepository
import com.emm.justchill.core.domain.transaction.Transaction

internal class FakeSpendSplitRepository : SpendSplitRepository {

    val ownShares: MutableList<Money> = mutableListOf()
    var failure: DomainException? = null

    override suspend fun split(spend: Transaction, ownShare: Money, loans: List<Loan>) {
        failure?.let { throw it }
        ownShares += ownShare
    }
}
