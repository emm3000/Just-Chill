package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

class RegisterPersonPaymentUseCaseTest {

    private val repository: RecordingPersonPaymentRepository = RecordingPersonPaymentRepository()

    private val clock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }

    private val today: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 28, 23, 59)
    private val tomorrow: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 29, 0, 0)

    private val tickets: Loan = loan("tickets", LocalDateTime(2026, Month.NOVEMBER, 22, 12, 0))
    private val fares: Loan = loan("fares", LocalDateTime(2026, Month.DECEMBER, 5, 12, 0))
    private val loansWithAna: LoansWithPerson = LoansWithPerson(
        personKey = "ana",
        direction = LoanDirection.Lent,
        balances = listOf(LoanBalance(fares, Money.Zero), LoanBalance(tickets, Money.Zero)),
    )

    private val insert: PersonPaymentInsert = PersonPaymentInsert(
        payment = PersonPayment(loansWithAna, Money(12_000L)),
        method = PaymentMethod.Transfer,
        paidAt = today,
        note = "Yape de Ana",
    )

    private val chosenId: LoanPaymentId = LoanPaymentId("chosen")

    private val expectedPayments: List<LoanPayment> = listOf(
        LoanPayment(
            LoanPaymentId("chosen"),
            tickets.id,
            Money(10_000L),
            PaymentMethod.Transfer,
            today,
            "Yape de Ana",
        ),
        LoanPayment(LoanPaymentId("payment-1"), fares.id, Money(2_000L), PaymentMethod.Transfer, today, "Yape de Ana"),
    )

    @Test
    fun `each loan reached gets a payment of its own`() = runTest {
        registerIn(repository)(chosenId, insert)

        assertEquals(expectedPayments, repository.written.single().loanPayments)
    }

    @Test
    fun `the first loan reached takes the id of the payment`() = runTest {
        registerIn(repository)(chosenId, insert)

        assertEquals(chosenId, repository.written.single().loanPayments.first().id)
    }

    @Test
    fun `the payments written are returned for the undo`() = runTest {
        assertEquals(expectedPayments, registerIn(repository)(chosenId, insert))
    }

    @Test
    fun `the loans shown go with the payments to be checked`() = runTest {
        registerIn(repository)(chosenId, insert)

        assertEquals(loansWithAna, repository.written.single().shownLoans)
    }

    @Test
    fun `a payment dated before every loan is accepted`() = runTest {
        val beforeEveryLoan = LocalDateTime(2026, Month.JANUARY, 1, 0, 0)

        val written: List<LoanPayment> = registerIn(repository)(chosenId, insert.copy(paidAt = beforeEveryLoan))

        assertEquals(listOf(beforeEveryLoan, beforeEveryLoan), written.map(LoanPayment::paidAt))
    }

    @Test
    fun `a payment dated tomorrow is refused`() = runTest {
        assertRefused(ValidationCode.DateInTheFuture, insert.copy(paidAt = tomorrow))
    }

    @Test
    fun `a payment of zero writes nothing`() = runTest {
        assertRefused(ValidationCode.AmountMustBePositive, insert.of(Money.Zero))
    }

    @Test
    fun `a payment above the person balance writes nothing`() = runTest {
        assertRefused(ValidationCode.PaymentExceedsBalance, insert.of(Money(20_001L)))
    }

    @Test
    fun `a failed write is not taken for a saved payment`() = runTest {
        val broken = RecordingPersonPaymentRepository(
            DomainException.DatabaseError(RuntimeException("disk full"), isDefect = false),
        )

        assertFailsWith<DomainException.DatabaseError> { registerIn(broken)(chosenId, insert) }
    }

    private suspend fun assertRefused(expected: ValidationCode, refused: PersonPaymentInsert) {
        val refusal: DomainException.ValidationError =
            assertFailsWith<DomainException.ValidationError> { registerIn(repository)(chosenId, refused) }

        assertEquals(expected, refusal.code)
        assertEquals(emptyList(), repository.written)
    }

    private fun PersonPaymentInsert.of(amount: Money): PersonPaymentInsert =
        copy(payment = payment.copy(amount = amount))

    private fun registerIn(repository: PersonPaymentRepository): RegisterPersonPaymentUseCase =
        RegisterPersonPaymentUseCase(repository, NumberedIds(), clock, TimeZone.UTC)

    private fun loan(id: String, lentAt: LocalDateTime): Loan =
        Loan(LoanId(id), "Ana", "ana", Money(10_000L), 0, Money(10_000L), "", lentAt)

    private class NumberedIds : UniqueIdProvider {

        private var given: Int = 0

        override val id: String
            get() = "payment-${++given}"
    }
}
