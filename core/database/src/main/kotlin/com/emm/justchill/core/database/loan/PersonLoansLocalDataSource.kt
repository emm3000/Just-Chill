package com.emm.justchill.core.database.loan

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.LoansWithPayments
import com.emm.justchill.core.domain.loan.LoanWithPayments
import kotlinx.coroutines.flow.Flow

class PersonLoansLocalDataSource(private val ledger: LedgerDatabase) {

    fun loansWithPayments(personKey: String): Flow<List<LoanWithPayments>> =
        ledger.observe({ loansQueries.loansWithPayments(personKey) }) { rows: Query<LoansWithPayments> ->
            rows.executeAsList().asLoansWithPayments()
        }
}
