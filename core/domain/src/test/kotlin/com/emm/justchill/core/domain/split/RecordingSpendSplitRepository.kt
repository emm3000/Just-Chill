package com.emm.justchill.core.domain.split

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.Transaction

internal class RecordingSpendSplitRepository : SpendSplitRepository {

    val written: MutableList<WrittenSplit> = mutableListOf()

    override suspend fun split(spend: Transaction, ownShare: Money, loans: List<Loan>) {
        written += WrittenSplit(spend, ownShare, loans)
    }

    data class WrittenSplit(val spend: Transaction, val ownShare: Money, val loans: List<Loan>)
}
