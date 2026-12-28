package com.emm.justchill.feature.report

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement

internal class QueryCountingDriver(private val driver: SqlDriver) : SqlDriver by driver {

    var queries: Int = 0
        private set

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> {
        queries += 1
        return driver.executeQuery(identifier, sql, mapper, parameters, binders)
    }
}
