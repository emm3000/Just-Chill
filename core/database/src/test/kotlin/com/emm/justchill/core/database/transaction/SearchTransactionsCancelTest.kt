package com.emm.justchill.core.database.transaction

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import kotlin.test.assertEquals

private const val ROWS: Int = 10
private const val ROWS_READ_WHEN_LEFT: Int = 3

class SearchTransactionsCancelTest {

    private var rowsRead: Int = 0
    private var search: Job? = null
    private val fixture = TransactionSearchFixture(
        onRowRead = {
            rowsRead++
            if (rowsRead == ROWS_READ_WHEN_LEFT) search?.cancel()
        },
    )

    @After
    fun tearDown() {
        fixture.close()
    }

    @Test
    fun `a search left while it reads stops at that row`() = runTest {
        repeat(ROWS) { index: Int ->
            fixture.insertTransaction(id = "tx-$index", description = "menu", occurredAt = "2026-12-27T12:00:00")
        }
        val left: Job = launch(start = CoroutineStart.LAZY) { fixture.search(query = "taxi") }
        search = left

        left.join()

        assertEquals(ROWS_READ_WHEN_LEFT, rowsRead)
    }
}
