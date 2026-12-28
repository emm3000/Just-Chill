package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.backup.replaceAllWith
import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.cash
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.food
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunch
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunchId
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunchUpdate
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.transport
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.yape
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class TransactionUndoTest {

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
    fun `taking back a save deletes the movement`() = runTest {
        ledger.transactionUndo.undoSave(lunchId, lunch)

        assertNull(ledger.transactions.find(lunchId))
    }

    @Test
    fun `a movement saved without a category is taken back`() = runTest {
        val uncategorized: TransactionInsert = lunch.copy(categoryId = null)
        ledger.transactions.create(lunchId, uncategorized)

        ledger.transactionUndo.undoSave(lunchId, uncategorized)

        assertNull(ledger.transactions.find(lunchId))
    }

    @Test
    fun `a save is taken back when its hour had fractions of a second`() = runTest {
        val savedNow: TransactionInsert =
            lunch.copy(occurredAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0, 5, 123_456_789))
        ledger.transactions.create(lunchId, savedNow)

        ledger.transactionUndo.undoSave(lunchId, savedNow)

        assertNull(ledger.transactions.find(lunchId))
    }

    @Test
    fun `the category created on the way stays after taking back the save`() = runTest {
        val gifts: CategoryUpsert = CategoryUpsert(CategoryId("gifts"), "Regalos", "gift", "pink", CategoryType.Spend)
        val gift: TransactionInsert = lunch.copy(categoryId = gifts.categoryId)
        ledger.categories.create(gifts)
        ledger.transactions.create(lunchId, gift)

        ledger.transactionUndo.undoSave(lunchId, gift)

        assertEquals(listOf("food", "gifts", "transport"), ledger.liveIds("categories", "categoryId"))
    }

    @Test
    fun `a movement written again leaves one that can be taken back`() = runTest {
        ledger.advance(1.seconds)
        val again: TransactionInsert = lunch.copy(categoryId = transport.categoryId)

        ledger.transactions.create(lunchId, again)

        assertEquals(transport.categoryId, ledger.transactions.find(lunchId)?.categoryId)
        ledger.transactionUndo.undoSave(lunchId, again)
        assertEquals(emptyList(), ledger.liveIds("transactions", "transactionId"))
    }

    @Test
    fun `a movement written again keeps whose it is`() = runTest {
        ledger.execute("UPDATE transactions SET userId = 'owner'")

        ledger.transactions.create(lunchId, lunch.copy(description = "Cena"))

        assertEquals(listOf("owner"), ledger.liveIds("transactions", "userId"))
    }

    @Test
    fun `a movement written again owes a backup`() = runTest {
        val before: Long? = ledger.snapshots.latestLocalChangeAt()
        ledger.advance(1.seconds)

        ledger.transactions.create(lunchId, lunch.copy(description = "Cena"))

        assertNotEquals(before, ledger.snapshots.latestLocalChangeAt())
    }

    @Test
    fun `a movement is written again in one transaction`() = runTest {
        ledger.assertWritesInOneTransaction { ledger.transactions.create(lunchId, lunch.copy(description = "Cena")) }
    }

    @Test
    fun `an edited movement is not written again`() = runTest {
        ledger.advance(1.seconds)
        ledger.transactions.update(lunchId, lunchUpdate.copy(amount = Money(2_500L)))

        assertNotWrittenAgain()
    }

    @Test
    fun `a deleted movement does not come back when it is written again`() = runTest {
        ledger.transactionUndo.deleteWithUndo(lunchId)

        assertNotWrittenAgain()
    }

    @Test
    fun `a movement whose deletion was undone is not written again`() = runTest {
        ledger.advance(1.seconds)
        ledger.transactionUndo.deleteWithUndo(lunchId)()

        assertNotWrittenAgain()
    }

    @Test
    fun `a split spend is not written again`() = runTest {
        val spend: Transaction = checkNotNull(ledger.transactions.find(lunchId))
        ledger.advance(1.seconds)
        ledger.splits.split(spend, ownShare = Money(800L), loans = listOf(UndoableLedger.anasLoan))

        assertNotWrittenAgain()
    }

    @Test
    fun `a movement written by a restore is not written again`() = runTest {
        val copy: LocalSnapshot = ledger.snapshots.export()
        ledger.advance(1.seconds)
        ledger.snapshots.replaceAllWith(copy)

        assertNotWrittenAgain()
    }

    @Test
    fun `an edit of any field in the same millisecond keeps the save`() = runTest {
        val edits: List<TransactionUpdate> = listOf(
            lunchUpdate.copy(amount = Money(1_801L)),
            lunchUpdate.copy(description = "Cena"),
            lunchUpdate.copy(accountId = cash.accountId),
            lunchUpdate.copy(categoryId = transport.categoryId),
            lunchUpdate.copy(categoryId = null),
            lunchUpdate.copy(type = TransactionType.Income, categoryId = null),
            lunchUpdate.copy(occurredAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 1)),
        )

        edits.forEach { edit: TransactionUpdate ->
            ledger.transactions.update(lunchId, edit)

            ledger.assertRefusedWithoutAWrite("$edit") { ledger.transactionUndo.undoSave(lunchId, lunch) }
        }
    }

    @Test
    fun `an edit put back by hand keeps the save`() = runTest {
        ledger.advance(1.milliseconds)
        ledger.transactions.update(lunchId, lunchUpdate)

        ledger.assertRefusedWithoutAWrite("put back") { ledger.transactionUndo.undoSave(lunchId, lunch) }
    }

    @Test
    fun `a save whose category was deleted meanwhile is kept`() = runTest {
        ledger.categories.delete(food.categoryId)

        ledger.assertRefusedWithoutAWrite("category") { ledger.transactionUndo.undoSave(lunchId, lunch) }
    }

    @Test
    fun `a save whose account was deleted meanwhile is kept`() = runTest {
        ledger.accounts.delete(yape.accountId)

        ledger.assertRefusedWithoutAWrite("account") { ledger.transactionUndo.undoSave(lunchId, lunch) }
    }

    @Test
    fun `a save written again by a restore is kept`() = runTest {
        val copy: LocalSnapshot = ledger.snapshots.export()
        ledger.advance(1.seconds)
        ledger.snapshots.replaceAllWith(copy)

        ledger.assertRefusedWithoutAWrite("restore") { ledger.transactionUndo.undoSave(lunchId, lunch) }
    }

    @Test
    fun `taking back a save twice says the second one did nothing`() = runTest {
        ledger.transactionUndo.undoSave(lunchId, lunch)

        ledger.assertRefusedWithoutAWrite("twice") { ledger.transactionUndo.undoSave(lunchId, lunch) }
    }

    @Test
    fun `a save that was never written is not taken back`() = runTest {
        ledger.execute("DELETE FROM transactions")

        ledger.assertRefusedWithoutAWrite("never written") { ledger.transactionUndo.undoSave(lunchId, lunch) }
    }

    @Test
    fun `a deleted movement comes back as it was`() = runTest {
        val before: Transaction? = ledger.transactions.find(lunchId)
        val undo: Undo = ledger.transactionUndo.deleteWithUndo(lunchId)
        val whileDeleted: Transaction? = ledger.transactions.find(lunchId)

        undo()

        assertNull(whileDeleted)
        assertEquals(before, ledger.transactions.find(lunchId))
    }

    @Test
    fun `a deleted movement comes back with the category it had already lost`() = runTest {
        ledger.categories.delete(food.categoryId)

        ledger.transactionUndo.deleteWithUndo(lunchId)()

        assertEquals(food.categoryId, ledger.transactions.find(lunchId)?.categoryId)
    }

    @Test
    fun `bringing back a movement twice says the second one did nothing`() = runTest {
        val undo: Undo = ledger.transactionUndo.deleteWithUndo(lunchId)
        undo()

        ledger.assertRefusedWithoutAWrite("twice") { undo() }
    }

    @Test
    fun `an undo does not reach a later deletion of the same movement`() = runTest {
        val firstUndo: Undo = ledger.transactionUndo.deleteWithUndo(lunchId)
        firstUndo()
        ledger.transactions.update(lunchId, lunchUpdate.copy(amount = Money(9_900L)))
        ledger.transactionUndo.deleteWithUndo(lunchId)

        ledger.assertRefusedWithoutAWrite("later deletion") { firstUndo() }
    }

    @Test
    fun `a deleted movement stays deleted when a parent changed in the same millisecond`() = runTest {
        val changes: Map<String, suspend () -> Unit> = mapOf(
            "account deleted" to { ledger.accounts.delete(yape.accountId) },
            "account renamed" to { ledger.accounts.update(yape.accountId, yape.copy(name = "Plin")) },
            "category deleted" to { ledger.categories.delete(food.categoryId) },
        )

        changes.forEach { (name: String, change: suspend () -> Unit) ->
            val undo: Undo = ledger.transactionUndo.deleteWithUndo(lunchId)
            change()

            ledger.assertRefusedWithoutAWrite(name) { undo() }
            ledger.execute("UPDATE accounts SET deletedAt = NULL")
            ledger.execute("UPDATE categories SET deletedAt = NULL")
            ledger.execute("UPDATE transactions SET deletedAt = NULL")
        }
    }

    @Test
    fun `a deleted movement stays out of a ledger replaced by a copy without it`() = runTest {
        val undo: Undo = ledger.transactionUndo.deleteWithUndo(lunchId)
        val copyWithoutTheLunch: LocalSnapshot = ledger.snapshots.export()
        ledger.advance(1.seconds)
        ledger.snapshots.replaceAllWith(copyWithoutTheLunch)

        ledger.assertRefusedWithoutAWrite("restore") { undo() }
    }

    @Test
    fun `a write after the clock was moved back still stops the undo`() = runTest {
        val undo: Undo = ledger.transactionUndo.deleteWithUndo(lunchId)
        ledger.advance((-1).days)
        ledger.loans.create(UndoableLedger.anasLoan)

        ledger.assertRefusedWithoutAWrite("clock moved back") { undo() }
    }

    @Test
    fun `a movement that is not there cannot be deleted`() = runTest {
        ledger.transactionUndo.deleteWithUndo(lunchId)

        assertFailsWith<DomainException.NotFound> { ledger.transactionUndo.deleteWithUndo(lunchId) }
    }

    @Test
    fun `taking back a save owes a backup`() = runTest {
        val before: Long? = ledger.snapshots.latestLocalChangeAt()
        ledger.advance(1.milliseconds)

        ledger.transactionUndo.undoSave(lunchId, lunch)

        assertNotEquals(before, ledger.snapshots.latestLocalChangeAt())
    }

    @Test
    fun `bringing back a movement owes a backup`() = runTest {
        val undo: Undo = ledger.transactionUndo.deleteWithUndo(lunchId)
        val afterTheDeletion: Long? = ledger.snapshots.latestLocalChangeAt()
        ledger.advance(1.milliseconds)

        undo()

        assertNotEquals(afterTheDeletion, ledger.snapshots.latestLocalChangeAt())
    }

    @Test
    fun `taking back a save writes inside a transaction`() = runTest {
        ledger.assertWritesInOneTransaction { ledger.transactionUndo.undoSave(lunchId, lunch) }
    }

    @Test
    fun `deleting a movement writes inside a transaction`() = runTest {
        ledger.assertWritesInOneTransaction { ledger.transactionUndo.deleteWithUndo(lunchId) }
    }

    @Test
    fun `bringing back a movement writes inside a transaction`() = runTest {
        val undo: Undo = ledger.transactionUndo.deleteWithUndo(lunchId)

        ledger.assertWritesInOneTransaction { undo() }
    }

    private suspend fun assertNotWrittenAgain() {
        val before: Map<String, List<String>> = ledger.rows()

        val refusal: DomainException.ValidationError =
            assertFailsWith<DomainException.ValidationError> { ledger.transactions.create(lunchId, lunch) }

        assertEquals(ValidationCode.MovementAlreadyNoted, refusal.code)
        assertEquals(before, ledger.rows())
    }
}
