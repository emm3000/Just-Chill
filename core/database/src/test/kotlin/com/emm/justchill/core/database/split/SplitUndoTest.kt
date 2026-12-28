package com.emm.justchill.core.database.split

import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.anasLoan
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunch
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunchId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.transaction.Transaction
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

class SplitUndoTest {

    private val ledger: UndoableLedger = UndoableLedger()

    @Before
    fun splitTheLunch(): Unit = runBlocking {
        ledger.saveTheParents()
        ledger.transactions.create(lunchId, lunch)
        val spend: Transaction = requireNotNull(ledger.transactions.find(lunchId))
        ledger.splits.split(spend, ownShare = Money(800L), loans = listOf(anasLoan))
    }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `a save split in the same millisecond is kept`() = runTest {
        ledger.assertRefusedWithoutAWrite("split") { ledger.transactionUndo.undoSave(lunchId, lunch) }
    }

    @Test
    fun `deleting a split spend keeps its loans`() = runTest {
        ledger.transactionUndo.deleteWithUndo(lunchId)

        assertEquals(listOf("loan-ana"), ledger.liveIds("loans", "loanId"))
    }

    @Test
    fun `a split spend comes back with the share it had`() = runTest {
        ledger.transactionUndo.deleteWithUndo(lunchId)()

        assertEquals(Money(800L), ledger.transactions.find(lunchId)?.amount)
    }

    @Test
    fun `bringing back a loan of a split leaves its spend as it was`() = runTest {
        val spend: List<String> = ledger.rows().getValue("transactions")
        val undo: Undo = ledger.loanUndo.deleteWithUndo(anasLoan.id)
        val whileDeleted: List<String> = ledger.rows().getValue("transactions")

        undo()

        assertEquals(spend, whileDeleted)
        assertEquals(spend, ledger.rows().getValue("transactions"))
    }
}
