package com.emm.justchill.core.database.loan

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanWithLastPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.balancesByPersonAndDirection
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.atTime
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.concurrent.Executors
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

private const val IO_THREAD: String = "ledger-io"

class PersonBalanceRepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var loans: LoanRepository
    private lateinit var payments: LoanPaymentRepository
    private lateinit var balances: PersonBalanceRepository

    private val phoneClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }

    private val decemberFirst: LocalDate = LocalDate(2026, Month.DECEMBER, 1)
    private val decemberTenth: LocalDate = LocalDate(2026, Month.DECEMBER, 10)
    private val decemberTwentieth: LocalDate = LocalDate(2026, Month.DECEMBER, 20)

    private val lentToAna: Loan = loan(id = "lent", cents = 36_500L, direction = LoanDirection.Lent)
    private val borrowedFromAna: Loan = loan(id = "borrowed", cents = 8_000L, direction = LoanDirection.Borrowed)

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        val ledger = LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined)
        loans = DefaultLoanRepository(LoanLocalDataSource(ledger, phoneClock))
        payments = DefaultLoanPaymentRepository(LoanPaymentLocalDataSource(ledger, phoneClock))
        balances = DefaultPersonBalanceRepository(PersonBalanceLocalDataSource(ledger))
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `money lent to a person is apart from money borrowed from them`() = runTest {
        loans.create(lentToAna)
        loans.create(borrowedFromAna)

        assertEquals(
            listOf(
                ana(LoanDirection.Lent, PersonBalanceStatus.Open(Money(36_500L), since = decemberFirst)),
                ana(LoanDirection.Borrowed, PersonBalanceStatus.Open(Money(8_000L), since = decemberFirst)),
            ),
            balances.balancesInBothDirections().first(),
        )
    }

    @Test
    fun `two payments of one loan are both taken from it`() = runTest {
        loans.create(borrowedFromAna)
        payments.create(payment(id = "first", loan = borrowedFromAna, cents = 1_000L, paidOn = decemberTenth))
        payments.create(payment(id = "second", loan = borrowedFromAna, cents = 2_000L, paidOn = decemberTwentieth))

        assertEquals(PersonBalanceStatus.Open(Money(5_000L), since = decemberFirst), onlyStatus())
    }

    @Test
    fun `a settled person keeps the day of the last payment`() = runTest {
        loans.create(borrowedFromAna)
        payments.create(payment(id = "last", loan = borrowedFromAna, cents = 7_000L, paidOn = decemberTwentieth))
        payments.create(payment(id = "earlier", loan = borrowedFromAna, cents = 1_000L, paidOn = decemberTenth))

        assertEquals(PersonBalanceStatus.Settled(lastPaidOn = decemberTwentieth), onlyStatus())
    }

    @Test
    fun `a deleted payment no longer counts`() = runTest {
        loans.create(borrowedFromAna)
        payments.create(payment(id = "deleted", loan = borrowedFromAna, cents = 8_000L, paidOn = decemberTenth))
        payments.delete(LoanPaymentId("deleted"))

        assertEquals(PersonBalanceStatus.Open(Money(8_000L), since = decemberFirst), onlyStatus())
    }

    @Test
    fun `a deleted loan no longer counts`() = runTest {
        loans.create(borrowedFromAna)
        loans.create(lentToAna)
        loans.delete(borrowedFromAna.id)

        assertEquals(listOf(LoanDirection.Lent), balances.balancesInBothDirections().first().map { it.direction })
    }

    @Test
    fun `the loans are grouped by person on the dispatcher of the ledger`() = runTest {
        val io: ExecutorCoroutineDispatcher =
            Executors.newSingleThreadExecutor { work: Runnable -> Thread(work, IO_THREAD) }.asCoroutineDispatcher()
        val onIo = LedgerDatabase(JustChillDatabase(driver), io)
        val groupedOn: MutableList<String> = mutableListOf()
        mockkStatic(List<LoanWithLastPayment>::balancesByPersonAndDirection)
        every { any<List<LoanWithLastPayment>>().balancesByPersonAndDirection() } answers {
            groupedOn += Thread.currentThread().name
            emptyList()
        }

        try {
            DefaultPersonBalanceRepository(PersonBalanceLocalDataSource(onIo)).balancesInBothDirections().first()
        } finally {
            unmockkStatic(List<LoanWithLastPayment>::balancesByPersonAndDirection)
            io.close()
        }

        assertEquals(IO_THREAD, groupedOn.single().substringBefore(" @"))
    }

    private suspend fun onlyStatus(): PersonBalanceStatus = balances.balancesInBothDirections().first().single().status

    private fun ana(direction: LoanDirection, status: PersonBalanceStatus): DirectedPersonBalance =
        DirectedPersonBalance(personKey = "ana", personName = "Ana", direction = direction, status = status)

    private fun loan(id: String, cents: Long, direction: LoanDirection): Loan = Loan(
        id = LoanId(id),
        personName = "Ana",
        personKey = "ana",
        principal = Money(cents),
        interestBps = 0,
        totalDue = Money(cents),
        note = "",
        lentAt = decemberFirst.atTime(noon),
        direction = direction,
    )

    private fun payment(id: String, loan: Loan, cents: Long, paidOn: LocalDate): LoanPayment = LoanPayment(
        id = LoanPaymentId(id),
        loanId = loan.id,
        amount = Money(cents),
        method = PaymentMethod.Cash,
        paidAt = paidOn.atTime(noon),
        note = "",
    )

    private companion object {
        val noon: LocalTime = LocalTime(hour = 12, minute = 0)
    }
}
