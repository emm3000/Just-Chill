package com.emm.justchill.core.database.shared

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement

internal class WritesOutsideTransactions(private val driver: SqlDriver) : SqlDriver by driver {

    val statements: MutableList<String> = mutableListOf()

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        if (driver.currentTransaction() == null) statements += sql
        return driver.execute(identifier, sql, parameters, binders)
    }
}
