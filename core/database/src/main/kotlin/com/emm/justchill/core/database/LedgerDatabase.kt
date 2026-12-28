package com.emm.justchill.core.database

import app.cash.sqldelight.Query
import app.cash.sqldelight.coroutines.asFlow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class LedgerDatabase(private val database: JustChillDatabase, private val io: CoroutineDispatcher) {

    suspend fun <T> onIo(statements: JustChillDatabase.() -> T): T = withContext(io) { database.statements() }

    fun <Row : Any, T> observe(
        query: JustChillDatabase.() -> Query<Row>,
        read: CoroutineScope.(Query<Row>) -> T,
    ): Flow<T> = database.query()
        .asFlow()
        .map { changed: Query<Row> -> withContext(io) { read(changed) } }
}
