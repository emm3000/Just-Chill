package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.backup.replaceAllWith
import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.anasLoan
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.anasOtherLoan
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.firstPayment
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.paymentOfTheOtherLoan
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.secondPayment
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.flow.first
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class LoanUndoTest {

    private val ledger: UndoableLedger = UndoableLedger()

    @Before
    fun saveTheLoan(): Unit = runBlocking {
        ledger.saveTheParents()
        ledger.loans.create(anasLoan)
    }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `taking back a debt deletes it`() = runTest {
        ledger.loanUndo.undoSave(anasLoan)

        assertNull(ledger.loans.byId(anasLoan.id).first())
    }

    @Test
    fun `a debt is taken back when its hour had fractions of a second`() = runTest {
        val savedNow: Loan = anasOtherLoan.copy(lentAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0, 5, 123_456_789))
        ledger.loans.create(savedNow)

        ledger.loanUndo.undoSave(savedNow)

        assertNull(ledger.loans.byId(savedNow.id).first())
    }

    @Test
    fun `a debt written again under its id leaves one debt that can be taken back`() = runTest {
        val writtenAgain: Loan = anasLoan.copy(personName = "Beto", personKey = "beto")
        ledger.advance(1.seconds)
        ledger.loans.create(writtenAgain)

        assertEquals(listOf(anasLoan.id.value), ledger.liveIds("loans", "loanId"))
        assertEquals(writtenAgain, ledger.loans.byId(anasLoan.id).first())

        ledger.loanUndo.undoSave(writtenAgain)

        assertNull(ledger.loans.byId(anasLoan.id).first())
    }

    @Test
    fun `a debt written again keeps whose it is`() = runTest {
        ledger.execute("UPDATE loans SET userId = 'owner'")
        ledger.loans.create(anasLoan.copy(note = "Otra nota"))

        assertEquals(listOf("owner"), ledger.liveIds("loans", "userId"))
    }

    @Test
    fun `a debt written again owes a backup`() = runTest {
        val before: Long? = ledger.snapshots.latestLocalChangeAt()
        ledger.advance(1.seconds)

        ledger.loans.create(anasLoan.copy(note = "Otra nota"))

        assertNotEquals(before, ledger.snapshots.latestLocalChangeAt())
    }

    @Test
    fun `an edited debt is not written again`() = runTest {
        ledger.advance(1.seconds)
        ledger.loans.update(anasLoan.copy(principal = Money(8_000L), totalDue = Money(8_000L), note = "Editada"))

        assertNotWrittenAgain()
    }

    @Test
    fun `a deleted debt does not come back when it is written again`() = runTest {
        ledger.loans.delete(anasLoan.id)

        assertNotWrittenAgain()
    }

    @Test
    fun `a debt with a payment is not written again`() = runTest {
        ledger.payments.create(firstPayment)

        assertNotWrittenAgain()
    }

    @Test
    fun `a debt whose payment was deleted is not written again`() = runTest {
        ledger.payments.create(firstPayment)
        ledger.payments.delete(firstPayment.id)

        assertNotWrittenAgain()
    }

    @Test
    fun `an edit of any field in the same millisecond keeps the debt`() = runTest {
        val edits: List<Loan> = listOf(
            anasLoan.copy(personName = "ANA"),
            anasLoan.copy(personKey = "beto"),
            anasLoan.copy(principal = Money(10_001L)),
            anasLoan.copy(interestBps = 1),
            anasLoan.copy(totalDue = Money(10_001L)),
            anasLoan.copy(note = "Otra cosa"),
            anasLoan.copy(lentAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 1)),
        )

        edits.forEach { edit: Loan ->
            ledger.loans.update(edit)

            ledger.assertRefusedWithoutAWrite("$edit") { ledger.loanUndo.undoSave(anasLoan) }
        }
    }

    @Test
    fun `an edit put back by hand keeps the debt`() = runTest {
        ledger.advance(1.milliseconds)
        ledger.loans.update(anasLoan)

        ledger.assertRefusedWithoutAWrite("put back") { ledger.loanUndo.undoSave(anasLoan) }
    }

    @Test
    fun `a debt that was paid meanwhile is kept`() = runTest {
        ledger.payments.create(firstPayment)

        ledger.assertRefusedWithoutAWrite("paid") { ledger.loanUndo.undoSave(anasLoan) }
    }

    @Test
    fun `taking back a debt twice says the second one did nothing`() = runTest {
        ledger.loanUndo.undoSave(anasLoan)

        ledger.assertRefusedWithoutAWrite("twice") { ledger.loanUndo.undoSave(anasLoan) }
    }

    @Test
    fun `deleting a debt deletes its payments with it`() = runTest {
        ledger.loans.create(anasOtherLoan)
        ledger.payments.create(firstPayment)
        ledger.payments.create(paymentOfTheOtherLoan)

        ledger.loanUndo.deleteWithUndo(anasLoan.id)

        assertEquals(listOf("loan-ana-2"), ledger.liveIds("loans", "loanId"))
        assertEquals(listOf("payment-3"), ledger.liveIds("loan_payments", "paymentId"))
    }

    @Test
    fun `a debt comes back with the payments that went with it`() = runTest {
        ledger.payments.create(firstPayment)
        ledger.payments.create(secondPayment)
        val before: Map<String, List<String>> = ledger.rows()

        ledger.loanUndo.deleteWithUndo(anasLoan.id)()

        assertEquals(before, ledger.rows())
    }

    @Test
    fun `a payment deleted before its debt in the same millisecond stays deleted`() = runTest {
        ledger.payments.create(firstPayment)
        ledger.payments.create(secondPayment)
        ledger.payments.delete(firstPayment.id)

        ledger.loanUndo.deleteWithUndo(anasLoan.id)()

        assertEquals(listOf("payment-2"), ledger.liveIds("loan_payments", "paymentId"))
    }

    @Test
    fun `a payment that the app cannot read comes back with its debt`() = runTest {
        ledger.payments.create(firstPayment)
        ledger.execute("UPDATE loan_payments SET method = 'Barter'")

        ledger.loanUndo.deleteWithUndo(anasLoan.id)()

        assertEquals(listOf("payment-1"), ledger.liveIds("loan_payments", "paymentId"))
    }

    @Test
    fun `bringing back a debt twice says the second one did nothing`() = runTest {
        val undo: Undo = ledger.loanUndo.deleteWithUndo(anasLoan.id)
        undo()

        ledger.assertRefusedWithoutAWrite("twice") { undo() }
    }

    @Test
    fun `an undo does not reach a later deletion of the same debt`() = runTest {
        val firstUndo: Undo = ledger.loanUndo.deleteWithUndo(anasLoan.id)
        firstUndo()
        ledger.loans.update(anasLoan.copy(note = "Otra cosa"))
        ledger.loans.delete(anasLoan.id)

        ledger.assertRefusedWithoutAWrite("later deletion") { firstUndo() }
    }

    @Test
    fun `a deleted debt stays out of a ledger replaced by a copy without it`() = runTest {
        val undo: Undo = ledger.loanUndo.deleteWithUndo(anasLoan.id)
        val copyWithoutTheDebt: LocalSnapshot = ledger.snapshots.export()
        ledger.advance(1.seconds)
        ledger.snapshots.replaceAllWith(copyWithoutTheDebt)

        ledger.assertRefusedWithoutAWrite("restore") { undo() }
    }

    @Test
    fun `a debt that is not there cannot be deleted`() = runTest {
        ledger.loans.delete(anasLoan.id)

        assertFailsWith<DomainException.NotFound> { ledger.loanUndo.deleteWithUndo(anasLoan.id) }
    }

    @Test
    fun `a deletion that fails at the payments keeps the debt`() = runTest {
        ledger.payments.create(firstPayment)
        refusePaymentUpdates()
        val before: Map<String, List<String>> = ledger.rows()

        assertFailsWith<DomainException> { ledger.loanUndo.deleteWithUndo(anasLoan.id) }

        assertEquals(before, ledger.rows())
    }

    @Test
    fun `an undo that fails at the payments leaves the debt deleted`() = runTest {
        ledger.payments.create(firstPayment)
        val undo: Undo = ledger.loanUndo.deleteWithUndo(anasLoan.id)
        refusePaymentUpdates()
        val before: Map<String, List<String>> = ledger.rows()

        assertFailsWith<DomainException> { undo() }

        assertEquals(before, ledger.rows())
    }

    @Test
    fun `taking back a debt writes inside a transaction`() = runTest {
        ledger.assertWritesInOneTransaction { ledger.loanUndo.undoSave(anasLoan) }
    }

    @Test
    fun `taking back a debt owes a backup`() = runTest {
        val before: Long? = ledger.snapshots.latestLocalChangeAt()
        ledger.advance(1.milliseconds)

        ledger.loanUndo.undoSave(anasLoan)

        assertNotEquals(before, ledger.snapshots.latestLocalChangeAt())
    }

    @Test
    fun `bringing back a debt owes a backup`() = runTest {
        val undo: Undo = ledger.loanUndo.deleteWithUndo(anasLoan.id)
        val afterTheDeletion: Long? = ledger.snapshots.latestLocalChangeAt()
        ledger.advance(1.milliseconds)

        undo()

        assertNotEquals(afterTheDeletion, ledger.snapshots.latestLocalChangeAt())
    }

    private fun refusePaymentUpdates() {
        ledger.execute(
            "CREATE TRIGGER refuse_payments BEFORE UPDATE ON loan_payments BEGIN SELECT RAISE(ABORT, 'refused'); END",
        )
    }

    private suspend fun assertNotWrittenAgain() {
        val before: Map<String, List<String>> = ledger.rows()

        val refusal: DomainException.ValidationError =
            assertFailsWith<DomainException.ValidationError> { ledger.loans.create(anasLoan) }

        assertEquals(ValidationCode.LoanAlreadyNoted, refusal.code)
        assertEquals(before, ledger.rows())
    }
}
