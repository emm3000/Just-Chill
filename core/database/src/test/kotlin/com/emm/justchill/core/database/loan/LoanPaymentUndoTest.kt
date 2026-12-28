package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.anasLoan
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.anasOtherLoan
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.firstPayment
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.paymentOfTheOtherLoan
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.secondPayment
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException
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
import kotlin.time.Duration.Companion.milliseconds

class LoanPaymentUndoTest {

    private val ledger: UndoableLedger = UndoableLedger()
    private val savedTogether: List<LoanPayment> = listOf(firstPayment, paymentOfTheOtherLoan)

    @Before
    fun saveAPaymentThatReachedTwoLoans(): Unit = runBlocking {
        ledger.saveTheParents()
        ledger.loans.create(anasLoan)
        ledger.loans.create(anasOtherLoan)
        ledger.payments.create(secondPayment)
        savedTogether.forEach { payment: LoanPayment -> ledger.payments.create(payment) }
    }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `taking back a payment deletes every one that the save wrote`() = runTest {
        ledger.paymentUndo.undoSave(savedTogether)

        assertEquals(listOf("payment-2"), livePayments())
    }

    @Test
    fun `a payment is taken back when its hour had fractions of a second`() = runTest {
        val savedNow: LoanPayment = firstPayment.copy(
            id = LoanPaymentId("payment-now"),
            paidAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0, 5, 123_456_789),
        )
        ledger.payments.create(savedNow)

        ledger.paymentUndo.undoSave(listOf(savedNow))

        assertEquals(listOf("payment-1", "payment-2", "payment-3"), livePayments())
    }

    @Test
    fun `an edit of any field of the last one in the same millisecond keeps them all`() = runTest {
        val edits: List<LoanPayment> = listOf(
            paymentOfTheOtherLoan.copy(amount = Money(2_001L)),
            paymentOfTheOtherLoan.copy(method = PaymentMethod.Transfer),
            paymentOfTheOtherLoan.copy(paidAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 1)),
            paymentOfTheOtherLoan.copy(note = "Otra cosa"),
        )

        edits.forEach { edit: LoanPayment ->
            ledger.payments.update(edit)

            ledger.assertRefusedWithoutAWrite("$edit") { ledger.paymentUndo.undoSave(savedTogether) }
        }
    }

    @Test
    fun `an edit put back by hand keeps them all`() = runTest {
        ledger.advance(1.milliseconds)
        ledger.payments.update(paymentOfTheOtherLoan)

        ledger.assertRefusedWithoutAWrite("put back") { ledger.paymentUndo.undoSave(savedTogether) }
    }

    @Test
    fun `one of them deleted meanwhile keeps the others`() = runTest {
        ledger.payments.delete(paymentOfTheOtherLoan.id)

        ledger.assertRefusedWithoutAWrite("one deleted") { ledger.paymentUndo.undoSave(savedTogether) }
    }

    @Test
    fun `payments whose debt went away meanwhile are kept`() = runTest {
        ledger.execute("UPDATE loans SET deletedAt = 1 WHERE loanId = 'loan-ana-2'")

        ledger.assertRefusedWithoutAWrite("debt gone") { ledger.paymentUndo.undoSave(savedTogether) }
    }

    @Test
    fun `taking back a payment twice says the second one did nothing`() = runTest {
        ledger.paymentUndo.undoSave(savedTogether)

        ledger.assertRefusedWithoutAWrite("twice") { ledger.paymentUndo.undoSave(savedTogether) }
    }

    @Test
    fun `a deleted payment comes back as it was`() = runTest {
        val before: Map<String, List<String>> = ledger.rows()
        val undo: Undo = ledger.paymentUndo.deleteWithUndo(firstPayment.id)
        val whileDeleted: List<String> = livePayments()

        undo()

        assertEquals(listOf("payment-2", "payment-3"), whileDeleted)
        assertEquals(before, ledger.rows())
    }

    @Test
    fun `bringing back a payment twice says the second one did nothing`() = runTest {
        val undo: Undo = ledger.paymentUndo.deleteWithUndo(firstPayment.id)
        undo()

        ledger.assertRefusedWithoutAWrite("twice") { undo() }
    }

    @Test
    fun `a payment whose debt was deleted in the same millisecond stays deleted`() = runTest {
        val undo: Undo = ledger.paymentUndo.deleteWithUndo(firstPayment.id)
        ledger.loans.delete(anasLoan.id)

        ledger.assertRefusedWithoutAWrite("debt deleted") { undo() }
    }

    @Test
    fun `a payment that would no longer fit in its debt stays deleted`() = runTest {
        val undo: Undo = ledger.paymentUndo.deleteWithUndo(firstPayment.id)
        ledger.loans.update(anasLoan.copy(principal = Money(2_000L), totalDue = Money(2_000L)))

        ledger.assertRefusedWithoutAWrite("debt lowered") { undo() }
    }

    @Test
    fun `an undo does not reach a later deletion of the same payment`() = runTest {
        val firstUndo: Undo = ledger.paymentUndo.deleteWithUndo(firstPayment.id)
        firstUndo()
        ledger.payments.update(firstPayment.copy(note = "Otra cosa"))
        ledger.payments.delete(firstPayment.id)

        ledger.assertRefusedWithoutAWrite("later deletion") { firstUndo() }
    }

    @Test
    fun `a payment deleted before another write to the ledger stays deleted`() = runTest {
        val undo: Undo = ledger.paymentUndo.deleteWithUndo(firstPayment.id)
        ledger.advance(1.milliseconds)
        ledger.loans.update(anasOtherLoan)

        ledger.assertRefusedWithoutAWrite("another write") { undo() }
    }

    @Test
    fun `a payment that is not there cannot be deleted`() = runTest {
        ledger.payments.delete(firstPayment.id)

        assertFailsWith<DomainException.NotFound> { ledger.paymentUndo.deleteWithUndo(firstPayment.id) }
    }

    @Test
    fun `deleting a payment writes inside a transaction`() = runTest {
        ledger.assertWritesInOneTransaction { ledger.paymentUndo.deleteWithUndo(firstPayment.id) }
    }

    @Test
    fun `bringing back a payment writes inside a transaction`() = runTest {
        val undo: Undo = ledger.paymentUndo.deleteWithUndo(firstPayment.id)

        ledger.assertWritesInOneTransaction { undo() }
    }

    @Test
    fun `taking back a payment owes a backup`() = runTest {
        val before: Long? = ledger.snapshots.latestLocalChangeAt()
        ledger.advance(1.milliseconds)

        ledger.paymentUndo.undoSave(savedTogether)

        assertNotEquals(before, ledger.snapshots.latestLocalChangeAt())
    }

    @Test
    fun `bringing back a payment owes a backup`() = runTest {
        val undo: Undo = ledger.paymentUndo.deleteWithUndo(firstPayment.id)
        val afterTheDeletion: Long? = ledger.snapshots.latestLocalChangeAt()
        ledger.advance(1.milliseconds)

        undo()

        assertNotEquals(afterTheDeletion, ledger.snapshots.latestLocalChangeAt())
    }

    private fun livePayments(): List<String> = ledger.liveIds("loan_payments", "paymentId")
}
