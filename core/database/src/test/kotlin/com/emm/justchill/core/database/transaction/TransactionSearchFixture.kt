package com.emm.justchill.core.database.transaction

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.SEARCH_RESULT_LIMIT
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

internal class TransactionSearchFixture(onRowRead: () -> Unit = {}) {

    val driver: JdbcSqliteDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    val dataSource: TransactionLocalDataSource

    init {
        JustChillDatabase.Schema.create(driver)
        val db: JustChillDatabase = JustChillDatabase(RowCountingDriver(driver, onRowRead))
        dataSource = TransactionLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined), Clock.System)
        exec("PRAGMA foreign_keys=ON")
        exec(
            "INSERT INTO accounts(accountId, name, type, currency, updatedAt, createdAt) " +
                "VALUES ('acc-1', 'Cuenta', 'Bank', 'PEN', 1, 1)",
        )
    }

    suspend fun search(
        query: String,
        categoryIds: Set<String> = emptySet(),
        minAmountCents: Long? = null,
        maxAmountCents: Long? = null,
    ): List<TransactionWithCategory> = dataSource.newestMatches(
        filter = TransactionFilter(
            query = query,
            categoryIds = categoryIds.map(::CategoryId).toSet(),
            minAmount = minAmountCents?.let(::Money),
            maxAmount = maxAmountCents?.let(::Money),
        ),
        rowLimit = SEARCH_RESULT_LIMIT,
    ).first()

    fun exec(sql: String) {
        driver.execute(identifier = null, sql = sql, parameters = 0)
    }

    fun insertCategory(id: String, categoryType: String = "Spend", name: String = "Categoria") {
        exec(
            "INSERT INTO categories(categoryId, name, icon, color, categoryType, updatedAt, createdAt) " +
                "VALUES ('$id', '$name', 'icon', 'green', '$categoryType', 1, 1)",
        )
    }

    fun insertTransaction(
        id: String,
        description: String,
        occurredAt: String,
        amount: Long = 100L,
        categoryId: String? = null,
        deletedAt: Long? = null,
    ) {
        val categorySql: String = categoryId?.let { "'$it'" } ?: "NULL"
        val deletedSql: String = deletedAt?.toString() ?: "NULL"
        exec(
            "INSERT INTO transactions(transactionId, type, amount, description, occurredAt, categoryId, " +
                "accountId, createdAt, updatedAt, deletedAt) " +
                "VALUES ('$id', 'Spend', $amount, '$description', '$occurredAt', $categorySql, 'acc-1', 1, 1, " +
                "$deletedSql)",
        )
    }

    fun close() {
        driver.close()
    }
}
