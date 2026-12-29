package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunch
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunchId
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunchUpdate
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.transaction.Transaction
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

class ObserveTransactionTest {

    private val ledger: UndoableLedger = UndoableLedger()

    @Before
    fun saveTheLunch(): Unit = runBlocking {
        ledger.saveTheParents()
        ledger.transactions.create(lunchId, lunch)
    }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `an edited movement is given again`() = runTest {
        val given: List<Transaction?> = recordTheLunch()

        ledger.transactions.update(lunchId, lunchUpdate.copy(amount = Money(2_500L)))
        runCurrent()

        assertEquals(listOf<Money?>(Money(1_800L), Money(2_500L)), given.map { it?.amount })
    }

    @Test
    fun `a deleted movement is given as null`() = runTest {
        val given: List<Transaction?> = recordTheLunch()

        ledger.transactionUndo.deleteWithUndo(lunchId)
        runCurrent()

        assertEquals(listOf(lunchId, null), given.map { it?.transactionId })
    }

    @Test
    fun `a movement brought back is given again`() = runTest {
        val undo: Undo = ledger.transactionUndo.deleteWithUndo(lunchId)
        val given: List<Transaction?> = recordTheLunch()

        undo()
        runCurrent()

        assertEquals(listOf(null, lunchId), given.map { it?.transactionId })
    }

    private fun TestScope.recordTheLunch(): List<Transaction?> {
        val given: MutableList<Transaction?> = mutableListOf()
        backgroundScope.launch { ledger.transactions.observe(lunchId).collect { given += it } }
        runCurrent()
        return given
    }
}
