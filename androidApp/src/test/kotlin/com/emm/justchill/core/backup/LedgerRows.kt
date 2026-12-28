package com.emm.justchill.core.backup

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver

private val LEDGER_TABLES: List<String> = listOf(
    "accounts",
    "categories",
    "transactions",
    "recurring_movements",
    "loans",
    "loan_payments",
    "monthly_limits",
)

internal fun SqlDriver.everyLedgerRow(): Map<String, List<List<String?>>> =
    LEDGER_TABLES.associateWith { table: String ->
        val columns: Int = rowsOf("PRAGMA table_info($table)", columns = 1).size
        rowsOf("SELECT * FROM $table", columns)
    }

private fun SqlDriver.rowsOf(sql: String, columns: Int): List<List<String?>> = executeQuery(
    identifier = null,
    sql = sql,
    mapper = { cursor: SqlCursor ->
        val rows: MutableList<List<String?>> = mutableListOf()
        while (cursor.next().value) rows += List(columns) { column: Int -> cursor.getString(column) }
        QueryResult.Value(rows.toList())
    },
    parameters = 0,
).value
