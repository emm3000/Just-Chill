package com.emm.justchill.core.domain.split

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.Transaction

interface SpendSplitRepository {

    suspend fun split(spend: Transaction, ownShare: Money, loans: List<Loan>)
}
