package com.emm.justchill.core.database.loan

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class PersonLoansRepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var loans: LoanRepository
    private lateinit var payments: LoanPaymentRepository
    private lateinit var personLoans: PersonLoansRepository

    private val phoneClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }

    private val lent: Loan = loan(id = "lent", personKey = "ana", direction = LoanDirection.Lent)
    private val borrowed: Loan = loan(id = "borrowed", personKey = "ana", direction = LoanDirection.Borrowed)

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        val ledger = LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined)
        loans = DefaultLoanRepository(LoanLocalDataSource(ledger, phoneClock))
        payments = DefaultLoanPaymentRepository(LoanPaymentLocalDataSource(ledger, phoneClock))
        personLoans = DefaultPersonLoansRepository(PersonLoansLocalDataSource(ledger))
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `the loans of both directions are read together`() = runTest {
        loans.create(lent)
        loans.create(borrowed)

        assertEquals(setOf(lent, borrowed), loansWithAna().map { it.balance.loan }.toSet())
    }

    @Test
    fun `nobody else's loans are read`() = runTest {
        loans.create(lent)
        loans.create(loan(id = "other", personKey = "luis", direction = LoanDirection.Lent))

        assertEquals(listOf(lent), loansWithAna().map { it.balance.loan })
    }

    @Test
    fun `every loan carries its own payments`() = runTest {
        val first: LoanPayment = payment(id = "first", loan = lent, cents = 1_000L)
        val second: LoanPayment = payment(id = "second", loan = lent, cents = 2_000L)
        val back: LoanPayment = payment(id = "back", loan = borrowed, cents = 500L)
        listOf(lent, borrowed).forEach { loan: Loan -> loans.create(loan) }
        listOf(first, second, back).forEach { payment: LoanPayment -> payments.create(payment) }

        assertEquals(
            mapOf(lent.id to setOf(first, second), borrowed.id to setOf(back)),
            loansWithAna().associate { it.balance.loan.id to it.payments.toSet() },
        )
    }

    @Test
    fun `what was paid is the sum of the payments`() = runTest {
        loans.create(lent)
        payments.create(payment(id = "first", loan = lent, cents = 1_000L))
        payments.create(payment(id = "second", loan = lent, cents = 2_000L))

        assertEquals(listOf(Money(3_000L)), loansWithAna().map { it.balance.paidSoFar })
    }

    @Test
    fun `a loan nobody paid has no payments`() = runTest {
        loans.create(lent)

        assertEquals(listOf(emptyList()), loansWithAna().map { it.payments })
    }

    @Test
    fun `a deleted payment leaves its loan in place`() = runTest {
        loans.create(lent)
        payments.create(payment(id = "deleted", loan = lent, cents = 1_000L))
        payments.delete(LoanPaymentId("deleted"))

        assertEquals(listOf(Money.Zero), loansWithAna().map { it.balance.paidSoFar })
    }

    @Test
    fun `a deleted loan is not read`() = runTest {
        loans.create(lent)
        loans.create(borrowed)
        loans.delete(lent.id)

        assertEquals(listOf(borrowed), loansWithAna().map { it.balance.loan })
    }

    private suspend fun loansWithAna(): List<LoanWithPayments> = personLoans.loansInBothDirections("ana").first()

    private fun loan(id: String, personKey: String, direction: LoanDirection): Loan = Loan(
        id = LoanId(id),
        personName = personKey,
        personKey = personKey,
        principal = Money(10_000L),
        interestBps = 0,
        totalDue = Money(10_000L),
        note = "",
        lentAt = noon,
        direction = direction,
    )

    private fun payment(id: String, loan: Loan, cents: Long): LoanPayment = LoanPayment(
        id = LoanPaymentId(id),
        loanId = loan.id,
        amount = Money(cents),
        method = PaymentMethod.Cash,
        paidAt = noon,
        note = "Yape",
    )

    private companion object {
        val noon: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 1, 12, 0)
    }
}
