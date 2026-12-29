package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.backup.replaceAllWith
import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.anasLoan
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.firstPayment
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentUpdate
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.PersonPayment
import com.emm.justchill.core.domain.loan.PersonPaymentInsert
import com.emm.justchill.core.domain.loan.RegisterPersonPaymentUseCase
import com.emm.justchill.core.domain.loan.UpdateLoanPaymentUseCase
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class PersonPaymentRepositoryTest {

    private val ledger: UndoableLedger = UndoableLedger()
    private val clock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }
    private val numberedIds: UniqueIdProvider = object : UniqueIdProvider {
        private var given: Int = 0
        override val id: String
            get() = "payment-${++given}"
    }
    private val register: RegisterPersonPaymentUseCase =
        RegisterPersonPaymentUseCase(ledger.personPayments, numberedIds, clock, TimeZone.UTC)

    private val paidAt: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 28, 9, 30, 5, 123_456_789)

    private val tickets: Loan = lentToAna("tickets", LocalDateTime(2026, Month.NOVEMBER, 22, 12, 0))
    private val fares: Loan = lentToAna("fares", LocalDateTime(2026, Month.DECEMBER, 5, 12, 0))
    private val borrowedFromAna: Loan = lentToAna("borrowed", LocalDateTime(2026, Month.JANUARY, 1, 12, 0))
        .copy(direction = LoanDirection.Borrowed)

    @Before
    fun saveTwoLoansAndABorrowedOne(): Unit = runBlocking {
        ledger.loans.create(fares)
        ledger.loans.create(tickets)
        ledger.loans.create(borrowedFromAna)
    }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `a payment that reaches two loans is one payment in each`() = runTest {
        pay(12_000L)

        assertEquals(mapOf("tickets" to 0L, "fares" to 8_000L), remainingByLoan())
        assertEquals(listOf("payment-1", "payment-2"), livePayments())
    }

    @Test
    fun `money lent to a person never pays what was borrowed from them`() = runTest {
        pay(20_000L)

        assertEquals(mapOf("borrowed" to 10_000L), remainingByLoan(LoanDirection.Borrowed))
    }

    @Test
    fun `money paid back to a person never pays what was lent to them`() = runTest {
        pay(10_000L, LoanDirection.Borrowed)

        assertEquals(mapOf("tickets" to 10_000L, "fares" to 10_000L), remainingByLoan())
        assertEquals(mapOf("borrowed" to 0L), remainingByLoan(LoanDirection.Borrowed))
    }

    @Test
    fun `spellings that share a key are one person`() = runTest {
        ledger.loans.create(
            lentToAna("accented", LocalDateTime(2026, Month.JANUARY, 1, 12, 0))
                .copy(personName = " ÁNA ", personKey = personKey(" ÁNA ")),
        )

        pay(10_000L)

        assertEquals(mapOf("accented" to 0L, "tickets" to 10_000L, "fares" to 10_000L), remainingByLoan())
    }

    @Test
    fun `the loans of another person get nothing`() = runTest {
        ledger.loans.create(tickets.copy(id = LoanId("of-luis"), personName = "Luis", personKey = "luis"))

        pay(20_000L)

        assertEquals(mapOf("of-luis" to 10_000L), remainingByLoan(personKey = "luis"))
    }

    @Test
    fun `a loan is shown to be paid with every field it was noted with`() = runTest {
        val withInterest: Loan = tickets.copy(
            id = LoanId("with-interest"),
            personName = "Luis",
            personKey = "luis",
            interestBps = 250,
            totalDue = Money(10_250L),
        )
        ledger.loans.create(withInterest)

        assertEquals(listOf(withInterest), shownLoans(personKey = "luis").balances.map(LoanBalance::loan))
    }

    @Test
    fun `a deleted loan gets nothing`() = runTest {
        ledger.loans.delete(tickets.id)

        pay(1_000L)

        assertEquals(listOf(fares.id), storedPaymentsOf(fares).map(LoanPayment::loanId))
        assertEquals(emptyList(), storedPaymentsOf(tickets))
    }

    @Test
    fun `a deleted payment leaves room for another`() = runTest {
        val deleted: LoanPayment = pay(10_000L).single()
        ledger.payments.delete(deleted.id)

        pay(10_000L)

        assertEquals(mapOf("tickets" to 0L, "fares" to 10_000L), remainingByLoan())
    }

    @Test
    fun `payments already stored stay with their loan when another one becomes the oldest`() = runTest {
        val written: List<LoanPayment> = pay(4_000L)
        ledger.loans.update(fares.copy(lentAt = LocalDateTime(2026, Month.JANUARY, 1, 12, 0)))

        pay(1_000L)

        assertEquals(written.map(LoanPayment::id), storedPaymentsOf(tickets).map(LoanPayment::id))
        assertEquals(mapOf("tickets" to 6_000L, "fares" to 9_000L), remainingByLoan())
    }

    @Test
    fun `the payments of a loan go with it to another person`() = runTest {
        pay(4_000L)

        ledger.loans.update(tickets.copy(personName = "Luis", personKey = "luis"))

        assertEquals(mapOf("tickets" to 6_000L), remainingByLoan(personKey = "luis"))
    }

    @Test
    fun `an edited payment stays with its loan`() = runTest {
        val ofTheTickets: LoanPayment = pay(12_000L).first()

        edit(ofTheTickets, Money(9_000L))

        assertEquals(mapOf("tickets" to 1_000L, "fares" to 8_000L), remainingByLoan())
    }

    @Test
    fun `a payment raised above what its loan can take is refused`() = runTest {
        val ofTheFares: LoanPayment = pay(12_000L).last()

        val refusal: DomainException.ValidationError =
            assertFailsWith<DomainException.ValidationError> { edit(ofTheFares, Money(10_001L)) }

        assertEquals(ValidationCode.PaymentExceedsBalance, refusal.code)
        assertEquals(mapOf("tickets" to 0L, "fares" to 8_000L), remainingByLoan())
    }

    @Test
    fun `deleting one payment keeps the other that was written with it`() = runTest {
        val written: List<LoanPayment> = pay(12_000L)

        ledger.paymentUndo.deleteWithUndo(written.first().id)

        assertEquals(listOf("payment-2"), livePayments())
    }

    @Test
    fun `taking the payment back leaves every loan with what it had left`() = runTest {
        pay(3_000L)
        val before: LoansWithPerson = shownLoans()
        val written: List<LoanPayment> = pay(12_000L)
        val whilePaid: Map<String, Long> = remainingByLoan()

        ledger.paymentUndo.undoSave(written)

        assertEquals(mapOf("tickets" to 0L, "fares" to 5_000L), whilePaid)
        assertEquals(before, shownLoans())
    }

    @Test
    fun `another payment meanwhile refuses the payment`() = runTest {
        val elsewhere: LoanPayment = firstPayment.copy(id = LoanPaymentId("elsewhere"), loanId = tickets.id)

        assertRefusedAfter { ledger.payments.create(elsewhere) }
    }

    @Test
    fun `a lower total meanwhile refuses the payment`() = runTest {
        assertRefusedAfter { ledger.loans.update(fares.copy(totalDue = Money(9_999L))) }
    }

    @Test
    fun `another date meanwhile refuses the payment`() = runTest {
        assertRefusedAfter { ledger.loans.update(fares.copy(lentAt = LocalDateTime(2026, Month.MAY, 1, 12, 0))) }
    }

    @Test
    fun `another note meanwhile refuses the payment`() = runTest {
        assertRefusedAfter { ledger.loans.update(fares.copy(note = "Taxi")) }
    }

    @Test
    fun `a loan moved to another person meanwhile refuses the payment`() = runTest {
        assertRefusedAfter { ledger.loans.update(fares.copy(personName = "Luis", personKey = "luis")) }
    }

    @Test
    fun `a new loan meanwhile refuses the payment`() = runTest {
        assertRefusedAfter { ledger.loans.create(tickets.copy(id = LoanId("new"))) }
    }

    @Test
    fun `a loan deleted meanwhile refuses the payment`() = runTest {
        assertRefusedAfter { ledger.loans.delete(fares.id) }
    }

    @Test
    fun `a restore with other content meanwhile refuses the payment`() = runTest {
        val copy: LocalSnapshot = ledger.snapshots.export()
        pay(1_000L)

        assertRefusedAfter { ledger.snapshots.replaceAllWith(copy) }
    }

    @Test
    fun `the same payment saved twice is written once`() = runTest {
        val shown: LoansWithPerson = shownLoans()

        assertRefusedAfter { register(nextId(), insertOf(shown, 1_000L)) }
    }

    @Test
    fun `a payment repeated under its id is written once`() = runTest {
        val first: LoanPayment = pay(1_000L).single()

        assertAlreadyNoted(first.id)
    }

    @Test
    fun `a payment repeated under its id leaves the edit made meanwhile`() = runTest {
        val first: LoanPayment = pay(1_000L).single()
        edit(first, Money(2_000L))

        assertAlreadyNoted(first.id)
    }

    @Test
    fun `a deleted payment does not come back when it is repeated`() = runTest {
        val first: LoanPayment = pay(1_000L).single()
        ledger.payments.delete(first.id)

        assertAlreadyNoted(first.id)
    }

    @Test
    fun `a payment repeated under its id writes nothing in the next loan either`() = runTest {
        val first: LoanPayment = pay(10_000L).single()

        assertAlreadyNoted(first.id)
        assertEquals(mapOf("tickets" to 0L, "fares" to 10_000L), remainingByLoan())
    }

    @Test
    fun `a change in the other direction does not stop the payment`() = runTest {
        val shown: LoansWithPerson = shownLoans()
        ledger.loans.delete(borrowedFromAna.id)

        register(nextId(), insertOf(shown, 1_000L))

        assertEquals(mapOf("tickets" to 9_000L, "fares" to 10_000L), remainingByLoan())
    }

    @Test
    fun `a second payment that cannot be written takes the first with it`() = runTest {
        ledger.execute(
            "CREATE TRIGGER refuse_fares BEFORE INSERT ON loan_payments WHEN NEW.loanId = 'fares' " +
                "BEGIN SELECT RAISE(ABORT, 'refused'); END",
        )
        val before: Map<String, List<String>> = ledger.rows()

        assertFails { pay(12_000L) }

        assertEquals(before, ledger.rows())
    }

    @Test
    fun `the payments are written inside a transaction`() = runTest {
        ledger.assertWritesInOneTransaction { pay(12_000L) }
    }

    @Test
    fun `a payment owes a backup`() = runTest {
        val before: Long? = ledger.snapshots.latestLocalChangeAt()
        ledger.advance(1.milliseconds)

        pay(1_000L)

        assertNotEquals(before, ledger.snapshots.latestLocalChangeAt())
    }

    private suspend fun assertRefusedAfter(change: suspend () -> Unit) {
        val shown: LoansWithPerson = shownLoans()
        change()
        val before: Map<String, List<String>> = ledger.rows()

        val refusal: DomainException.ValidationError =
            assertFailsWith<DomainException.ValidationError> { register(nextId(), insertOf(shown, 1_000L)) }

        assertEquals(ValidationCode.LoansChangedMeanwhile, refusal.code)
        assertEquals(before, ledger.rows())
    }

    private suspend fun assertAlreadyNoted(paymentId: LoanPaymentId) {
        val before: Map<String, List<String>> = ledger.rows()

        val refusal: DomainException.ValidationError = assertFailsWith<DomainException.ValidationError> {
            register(paymentId, insertOf(shownLoans(), 1_000L))
        }

        assertEquals(ValidationCode.PaymentAlreadyNoted, refusal.code)
        assertEquals(before, ledger.rows())
    }

    private suspend fun pay(cents: Long, direction: LoanDirection = LoanDirection.Lent): List<LoanPayment> =
        register(nextId(), insertOf(shownLoans(direction), cents))

    private suspend fun edit(payment: LoanPayment, amount: Money) {
        val update: UpdateLoanPaymentUseCase =
            UpdateLoanPaymentUseCase(ledger.loans, ledger.payments, clock, TimeZone.UTC)
        val shown: LoanPayment = checkNotNull(ledger.payments.byId(payment.id).first())
        update(shown, LoanPaymentUpdate(amount, shown.method, shown.paidAt, shown.note))
    }

    private fun nextId(): LoanPaymentId = LoanPaymentId(numberedIds.id)

    private fun insertOf(shown: LoansWithPerson, cents: Long): PersonPaymentInsert =
        PersonPaymentInsert(PersonPayment(shown, Money(cents)), PaymentMethod.Cash, paidAt, "Yape de Ana")

    private suspend fun shownLoans(
        direction: LoanDirection = LoanDirection.Lent,
        personKey: String = "ana",
    ): LoansWithPerson = ledger.personPayments.loansWithPerson(personKey, direction).first()

    private suspend fun remainingByLoan(
        direction: LoanDirection = LoanDirection.Lent,
        personKey: String = "ana",
    ): Map<String, Long> = shownLoans(direction, personKey).balances
        .associate { balance: LoanBalance -> balance.loan.id.value to balance.remaining.cents }

    private suspend fun storedPaymentsOf(loan: Loan): List<LoanPayment> = ledger.payments.byLoan(loan.id).first()

    private fun livePayments(): List<String> = ledger.liveIds("loan_payments", "paymentId")

    private fun lentToAna(id: String, lentAt: LocalDateTime): Loan =
        anasLoan.copy(id = LoanId(id), lentAt = lentAt, direction = LoanDirection.Lent)
}
