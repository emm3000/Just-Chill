package com.emm.justchill.core.database.loan

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.InputStream
import kotlin.test.assertEquals
import kotlin.time.Clock

private const val VERSION_BEFORE_DIRECTIONS: Long = 7L

class OldDebtAfterMigrationTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var loans: LoanRepository
    private lateinit var balances: PersonBalanceRepository
    private lateinit var personLoans: PersonLoansRepository

    private val oldDebt = Loan(
        id = LoanId("old-debt"),
        personName = "Ana",
        personKey = "ana",
        principal = Money(50_000L),
        interestBps = 1_000,
        totalDue = Money(55_000L),
        note = "Pasaje",
        lentAt = LocalDateTime(2026, Month.AUGUST, 20, 9, 30),
        direction = LoanDirection.Lent,
    )

    @Before
    fun migrateAnOldDebt() {
        driver = JdbcSqliteDriver("jdbc:sqlite:${databaseOfVersion(VERSION_BEFORE_DIRECTIONS).path}")
        execute(
            "INSERT INTO loans(loanId, personName, personKey, principal, interestBps, totalDue, note, lentAt, " +
                "createdAt, updatedAt) " +
                "VALUES ('old-debt', 'Ana', 'ana', 50000, 1000, 55000, 'Pasaje', '2026-08-20T09:30:00', 1, 1)",
        )
        execute(
            "INSERT INTO loan_payments(paymentId, loanId, amount, method, paidAt, createdAt, updatedAt) " +
                "VALUES ('first-payment', 'old-debt', 20000, 'Cash', '2026-08-21T18:00:00', 1, 1)",
        )
        JustChillDatabase.Schema.migrate(driver, VERSION_BEFORE_DIRECTIONS, JustChillDatabase.Schema.version)
        val ledger = LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined)
        loans = DefaultLoanRepository(LoanLocalDataSource(ledger, Clock.System))
        balances = DefaultPersonBalanceRepository(PersonBalanceLocalDataSource(ledger))
        personLoans = DefaultPersonLoansRepository(PersonLoansLocalDataSource(ledger))
    }

    @After
    fun closeTheDatabase() {
        driver.close()
    }

    @Test
    fun `an old debt is read as lent`() = runTest {
        assertEquals(oldDebt, loans.byId(oldDebt.id).first())
    }

    @Test
    fun `an old debt stays in what its person owes`() = runTest {
        assertEquals(
            listOf(
                DirectedPersonBalance(
                    personKey = "ana",
                    personName = "Ana",
                    direction = LoanDirection.Lent,
                    status = PersonBalanceStatus.Open(Money(35_000L), since = LocalDate(2026, Month.AUGUST, 20)),
                ),
            ),
            balances.balancesInBothDirections().first(),
        )
    }

    @Test
    fun `an old debt stays in the list of its person`() = runTest {
        assertEquals(
            listOf(LoanBalance(oldDebt, Money(20_000L))),
            personLoans.loansInBothDirections("ana").first().map { it.balance },
        )
    }

    private fun databaseOfVersion(version: Long): File {
        val file: File = folder.newFile("$version.db")
        val schema: InputStream = checkNotNull(javaClass.getResourceAsStream("/$version.db"))
        schema.use { input: InputStream -> file.outputStream().use(input::copyTo) }
        return file
    }

    private fun execute(sql: String) {
        driver.execute(identifier = null, sql = sql, parameters = 0)
    }
}
