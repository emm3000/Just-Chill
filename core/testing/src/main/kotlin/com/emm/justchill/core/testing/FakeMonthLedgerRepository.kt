package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transform

class FakeMonthLedgerRepository(vararg transactions: TransactionWithCategory) : MonthLedgerRepository {

    val isReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)
    val isHeld: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val transactions: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(transactions.toList())

    var reads: Int = 0
        private set

    override fun observe(month: YearMonth): Flow<MonthLedger> {
        reads++
        return readable(month)
            .combine(isHeld, ::Pair)
            .transform { [ledger: MonthLedger, isHeld: Boolean] -> if (!isHeld) emit(ledger) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun readable(month: YearMonth): Flow<MonthLedger> = isReadable.flatMapLatest { canRead: Boolean ->
        if (canRead) transactions.map { all -> monthLedgerOf(month, all) } else failedRead()
    }
}
