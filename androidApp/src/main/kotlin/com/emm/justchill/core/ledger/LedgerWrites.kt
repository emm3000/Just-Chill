package com.emm.justchill.core.ledger

import app.cash.sqldelight.Query
import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private val LEDGER_TABLES: Array<String> = arrayOf(
    "accounts",
    "categories",
    "transactions",
    "recurring_movements",
    "loans",
    "loan_payments",
    "monthly_limits",
)

internal class LedgerWrites(driver: SqlDriver) {

    private val _count: MutableStateFlow<Long> = MutableStateFlow(0L)
    val count: StateFlow<Long> = _count.asStateFlow()

    init {
        val countOne = Query.Listener { _count.update { count -> count + 1 } }
        driver.addListener(queryKeys = LEDGER_TABLES, listener = countOne)
    }
}
