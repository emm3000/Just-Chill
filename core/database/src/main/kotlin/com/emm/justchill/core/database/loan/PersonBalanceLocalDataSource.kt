package com.emm.justchill.core.database.loan

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LoansWithLastPayment
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.domain.loan.LoanWithLastPayment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PersonBalanceLocalDataSource(private val emmDatabase: JustChillDatabase) {

    fun loansWithLastPayment(): Flow<List<LoanWithLastPayment>> = emmDatabase.loansQueries
        .loansWithLastPayment()
        .asFlow()
        .mapToList(ioDispatcher)
        .map { rows: List<LoansWithLastPayment> -> rows.mapNotNull { row -> row.asLoanWithLastPaymentOrNull() } }
}
