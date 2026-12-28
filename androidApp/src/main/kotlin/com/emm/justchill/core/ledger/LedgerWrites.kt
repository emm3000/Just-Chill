package com.emm.justchill.core.ledger

import app.cash.sqldelight.Query
import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.asContextElement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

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

    private val isUncounted: ThreadLocal<Boolean> = ThreadLocal.withInitial { false }

    init {
        val countOne = Query.Listener { if (isUncounted.get() != true) _count.update { count -> count + 1 } }
        driver.addListener(queryKeys = LEDGER_TABLES, listener = countOne)
    }

    suspend fun <T> withoutCounting(write: suspend () -> T): T =
        withContext(isUncounted.asContextElement(value = true)) { write() }
}
