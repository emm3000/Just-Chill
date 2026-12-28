package com.emm.justchill.core.database.loan

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.LoansWithLastPayment
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.balancesByPersonAndDirection
import kotlinx.coroutines.flow.Flow

class PersonBalanceLocalDataSource(private val ledger: LedgerDatabase) {

    fun balancesInBothDirections(): Flow<List<DirectedPersonBalance>> =
        ledger.observe({ loansQueries.loansWithLastPayment() }) { rows: Query<LoansWithLastPayment> ->
            rows.executeAsList()
                .mapNotNull(LoansWithLastPayment::asLoanWithLastPaymentOrNull)
                .balancesByPersonAndDirection()
        }
}
