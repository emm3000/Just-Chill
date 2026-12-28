package com.emm.justchill.core.database.transaction

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement

internal class RowCountingDriver(private val driver: SqlDriver, private val onRowRead: () -> Unit) :
    SqlDriver by driver {

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> = driver.executeQuery(
        identifier = identifier,
        sql = sql,
        mapper = { cursor: SqlCursor -> mapper(RowCountingCursor(cursor, onRowRead)) },
        parameters = parameters,
        binders = binders,
    )
}

private class RowCountingCursor(private val cursor: SqlCursor, private val onRowRead: () -> Unit) :
    SqlCursor by cursor {

    override fun next(): QueryResult<Boolean> = cursor.next().also { onRowRead() }
}
