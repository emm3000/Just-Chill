package com.emm.justchill.shell

import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.Transactions
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

internal fun AppHostRule.ledgerRowsWithoutStamps(): List<Any> {
    val database: JustChillDatabase = get()
    val movements: List<Transactions> = database.transactionsQueries.all().executeAsList()
    val loans: List<Loans> = database.loansQueries.all().executeAsList()
    val payments: List<Loan_payments> = database.loan_paymentsQueries.all().executeAsList()
    val categories: List<Categories> = database.categoriesQueries.all().executeAsList()
    return movements.map { it.copy(updatedAt = 0L, syncState = "") } +
        loans.map { it.copy(updatedAt = 0L, syncState = "") } +
        payments.map { it.copy(updatedAt = 0L, syncState = "") } +
        categories.map { it.copy(updatedAt = 0L, syncState = "") }
}

internal suspend fun AppHostRule.liveMovements(): List<Transaction> {
    val ledger: TransactionRepository = get()
    return ledger.fetchAllWithCategory().first()
        .mapNotNull { listed: TransactionWithCategory -> ledger.find(listed.transactionId) }
}

internal fun AppHostRule.amountOf(movement: String): Money? = runBlocking {
    get<TransactionRepository>().find(TransactionId(movement))?.amount
}
