package com.emm.justchill.core.database.loan

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class LoanDirectionTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var loans: LoanRepository
    private lateinit var payments: LoanPaymentRepository
    private lateinit var balances: PersonBalanceRepository
    private lateinit var personPayments: PersonPaymentRepository

    private val phoneClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }

    private val lentToAna = Loan(
        id = LoanId("lent"),
        personName = "Ana",
        personKey = "ana",
        principal = Money(36_500L),
        interestBps = 0,
        totalDue = Money(36_500L),
        note = "",
        lentAt = LocalDateTime(2026, Month.DECEMBER, 1, 12, 0),
        direction = LoanDirection.Lent,
    )

    private val borrowedFromAna = Loan(
        id = LoanId("borrowed"),
        personName = "Anita",
        personKey = "ana",
        principal = Money(4_000L),
        interestBps = 0,
        totalDue = Money(4_000L),
        note = "",
        lentAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0),
        direction = LoanDirection.Borrowed,
    )

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        val ledger = LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined)
        loans = DefaultLoanRepository(LoanLocalDataSource(ledger, phoneClock))
        payments = DefaultLoanPaymentRepository(LoanPaymentLocalDataSource(ledger, phoneClock))
        balances = DefaultPersonBalanceRepository(PersonBalanceLocalDataSource(ledger))
        personPayments = DefaultPersonPaymentRepository(PersonPaymentLocalDataSource(ledger, phoneClock))
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `a borrowed loan is read back borrowed`() = runTest {
        loans.create(borrowedFromAna)

        assertEquals(borrowedFromAna, loans.byId(borrowedFromAna.id).first())
    }

    @Test
    fun `a loan saved without a direction is read back lent`() = runTest {
        driver.execute(
            identifier = null,
            sql = "INSERT INTO loans(loanId, personName, personKey, principal, totalDue, lentAt, createdAt, " +
                "updatedAt) VALUES ('lent', 'Ana', 'ana', 36500, 36500, '2026-12-01T12:00:00', 1, 1)",
            parameters = 0,
        )

        assertEquals(lentToAna, loans.byId(lentToAna.id).first())
    }

    @Test
    fun `whoever only lent to the reader owes them nothing`() = runTest {
        loans.create(borrowedFromAna)

        assertEquals(emptyList(), lentBalances())
    }

    @Test
    fun `a borrowed loan changes nothing in the balance of what was lent`() = runTest {
        loans.create(lentToAna)
        loans.create(borrowedFromAna)
        payments.create(paymentOf(borrowedFromAna, cents = 1_000L))

        assertEquals(
            listOf(PersonBalanceStatus.Open(Money(36_500L), since = LocalDate(2026, Month.DECEMBER, 1))),
            lentBalances(),
        )
    }

    @Test
    fun `a borrowed loan is not in the list of what was lent to its person`() = runTest {
        loans.create(lentToAna)
        loans.create(borrowedFromAna)
        payments.create(paymentOf(borrowedFromAna, cents = 1_000L))

        assertEquals(
            LoansWithPerson("ana", LoanDirection.Lent, listOf(LoanBalance(lentToAna, Money.Zero))),
            personPayments.loansWithPerson("ana", LoanDirection.Lent).first(),
        )
    }

    @Test
    fun `an edit never turns a borrowed loan into a lent one`() = runTest {
        loans.create(borrowedFromAna)

        loans.update(borrowedFromAna.copy(note = "Pasaje", direction = LoanDirection.Lent))

        assertEquals(borrowedFromAna.copy(note = "Pasaje"), loans.byId(borrowedFromAna.id).first())
    }

    private suspend fun lentBalances(): List<PersonBalanceStatus> = balances.balancesInBothDirections().first()
        .filter { it.direction == LoanDirection.Lent }
        .map { it.status }

    private fun paymentOf(loan: Loan, cents: Long): LoanPayment = LoanPayment(
        id = LoanPaymentId("payment-of-${loan.id.value}"),
        loanId = loan.id,
        amount = Money(cents),
        method = PaymentMethod.Cash,
        paidAt = LocalDateTime(2026, Month.DECEMBER, 21, 12, 0),
        note = "",
    )
}
