package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunch
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunchId
import com.emm.justchill.core.domain.shared.TransactionId
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FirstDayQueryTest {

    private val ledger: UndoableLedger = UndoableLedger()
    private val oldId: TransactionId = TransactionId("old")
    private val leapDay: LocalDate = LocalDate(2024, Month.FEBRUARY, 29)

    @Before
    fun saveTheParents(): Unit = runBlocking { ledger.saveTheParents() }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `the first day is that of the oldest movement`() = runTest {
        ledger.transactions.create(lunchId, lunch)
        saveAnOldMovement()

        assertEquals(leapDay, ledger.transactions.firstDay())
    }

    @Test
    fun `a ledger with no movement has no first day`() = runTest {
        assertNull(ledger.transactions.firstDay())
    }

    @Test
    fun `a deleted movement is not the first`() = runTest {
        ledger.transactions.create(lunchId, lunch)
        saveAnOldMovement()
        ledger.transactionUndo.deleteWithUndo(oldId)

        assertEquals(lunch.occurredAt.date, ledger.transactions.firstDay())
    }

    @Test
    fun `a movement of an unknown type is not the first`() = runTest {
        ledger.transactions.create(lunchId, lunch)
        saveAnOldMovement()
        ledger.execute("UPDATE transactions SET categoryId = NULL, type = 'Transfer' WHERE transactionId = 'old'")

        assertEquals(lunch.occurredAt.date, ledger.transactions.firstDay())
    }

    @Test
    fun `a ledger of only unknown types has no first day`() = runTest {
        saveAnOldMovement()
        ledger.execute("UPDATE transactions SET categoryId = NULL, type = 'Transfer'")

        assertNull(ledger.transactions.firstDay())
    }

    private suspend fun saveAnOldMovement() {
        ledger.transactions.create(oldId, lunch.copy(occurredAt = LocalDateTime(2024, Month.FEBRUARY, 29, 8, 0)))
    }
}
