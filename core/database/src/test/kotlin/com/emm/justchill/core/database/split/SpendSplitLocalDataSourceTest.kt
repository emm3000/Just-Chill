package com.emm.justchill.core.database.split

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.Transactions
import com.emm.justchill.core.database.loan.LoanLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionUndoLocalDataSource
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.sql.SQLException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

class SpendSplitLocalDataSourceTest {

    private val driver: SqlDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val database: JustChillDatabase = JustChillDatabase(driver)
    private val clock: MovableClock = MovableClock(savedAt)
    private val transactions: TransactionLocalDataSource =
        TransactionLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined), clock)
    private val transactionUndo: TransactionUndoLocalDataSource =
        TransactionUndoLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined), clock)
    private val loans: LoanLocalDataSource = LoanLocalDataSource(
        LedgerDatabase(database, Dispatchers.Unconfined),
        clock,
    )
    private val splits: SpendSplitLocalDataSource = SpendSplitLocalDataSource(
        LedgerDatabase(database, Dispatchers.Unconfined),
        clock,
    )

    @Before
    fun saveTheLunch() {
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        driver.execute(
            null,
            "INSERT INTO accounts(accountId, name, type, currency, updatedAt, createdAt) " +
                "VALUES ('yape', 'Yape', 'Wallet', 'PEN', 1, 1)",
            0,
        )
        runBlocking { transactions.create(lunch.transactionId.value, lunchInsert) }
        clock.instant = splitAt
    }

    @After
    fun closeTheDatabase() {
        driver.close()
    }

    @Test
    fun `the spend keeps everything but its amount`() = runTest {
        val before: Transactions = storedLunch()

        splits.split(lunch, ownShare = Money(4_000L), loans = listOf(anasLoan, betosLoan))

        val expected: Transactions = before.copy(amount = 4_000L, updatedAt = splitAt.toEpochMilliseconds())
        assertEquals(expected, storedLunch())
    }

    @Test
    fun `every loan is stored whole`() = runTest {
        splits.split(lunch, ownShare = Money(4_000L), loans = listOf(anasLoan, betosLoan))

        assertEquals(listOf(storedRow(anasLoan), storedRow(betosLoan)), storedLoans())
    }

    @Test
    fun `a failure on the last loan leaves the ledger as it was`() = runTest {
        val before: Transactions = storedLunch()
        val lastWithTheIdOfTheFirst: Loan = betosLoan.copy(id = anasLoan.id)

        assertFailsWith<SQLException> {
            splits.split(lunch, ownShare = Money(4_000L), loans = listOf(anasLoan, lastWithTheIdOfTheFirst))
        }

        assertEquals(before, storedLunch())
        assertEquals(emptyList(), storedLoans())
    }

    @Test
    fun `any edit made since the spend was read refuses the split`() = runTest {
        val edits: List<TransactionUpdate> = listOf(
            asSaved.copy(amount = Money(9_000L)),
            asSaved.copy(description = "Cena"),
            asSaved.copy(type = TransactionType.Income),
            asSaved.copy(occurredAt = LocalDateTime(2026, Month.DECEMBER, 21, 13, 45)),
        )

        edits.forEach { edit: TransactionUpdate ->
            transactions.update(lunch.transactionId.value, edit)
            val edited: Transactions = storedLunch()

            val error: DomainException.ValidationError =
                assertFailsWith<DomainException.ValidationError>("$edit") {
                    splits.split(lunch, ownShare = Money(4_000L), loans = listOf(anasLoan))
                }

            assertEquals(ValidationCode.SpendChangedMeanwhile, error.code, "$edit")
            assertEquals(edited, storedLunch(), "$edit")
            assertEquals(emptyList(), storedLoans(), "$edit")
        }
    }

    @Test
    fun `the same split written twice is refused the second time`() = runTest {
        splits.split(lunch, ownShare = Money(6_000L), loans = listOf(anasLoan))

        assertFailsWith<DomainException.ValidationError> {
            splits.split(lunch, ownShare = Money(6_000L), loans = listOf(betosLoan))
        }

        assertEquals(listOf(storedRow(anasLoan)), storedLoans())
    }

    @Test
    fun `a spend already split can be split again from what is left`() = runTest {
        splits.split(lunch, ownShare = Money(6_000L), loans = listOf(anasLoan))

        splits.split(lunch.copy(amount = Money(6_000L)), ownShare = Money(4_000L), loans = listOf(betosLoan))

        assertEquals(4_000L, storedLunch().amount)
        assertEquals(listOf(storedRow(anasLoan), storedRow(betosLoan)), storedLoans())
    }

    @Test
    fun `a deleted spend lends nothing`() = runTest {
        transactionUndo.delete(lunch.transactionId.value)

        assertFailsWith<DomainException.NotFound> {
            splits.split(lunch, ownShare = Money(4_000L), loans = listOf(anasLoan))
        }

        assertEquals(emptyList(), storedLoans())
    }

    @Test
    fun `deleting the spend afterwards keeps its loans`() = runTest {
        splits.split(lunch, ownShare = Money(4_000L), loans = listOf(anasLoan, betosLoan))

        transactionUndo.delete(lunch.transactionId.value)

        assertEquals(listOf(storedRow(anasLoan), storedRow(betosLoan)), storedLoans())
    }

    @Test
    fun `editing the spend afterwards keeps its loans`() = runTest {
        splits.split(lunch, ownShare = Money(4_000L), loans = listOf(anasLoan, betosLoan))

        transactions.update(lunch.transactionId.value, asSaved)

        assertEquals(listOf(storedRow(anasLoan), storedRow(betosLoan)), storedLoans())
    }

    @Test
    fun `deleting a loan afterwards keeps the reader's share`() = runTest {
        splits.split(lunch, ownShare = Money(4_000L), loans = listOf(anasLoan, betosLoan))

        loans.softDelete(anasLoan.id.value)

        assertEquals(4_000L, storedLunch().amount)
    }

    @Test
    fun `editing a loan afterwards keeps the reader's share`() = runTest {
        splits.split(lunch, ownShare = Money(4_000L), loans = listOf(anasLoan, betosLoan))

        loans.update(anasLoan.copy(principal = Money(500L), totalDue = Money(500L)))

        assertEquals(4_000L, storedLunch().amount)
    }

    private fun storedLunch(): Transactions = database.transactionsQueries.find("lunch").executeAsOne()

    private fun storedLoans(): List<Loans> = database.loansQueries.all().executeAsList().sortedBy(Loans::loanId)

    private fun storedRow(loan: Loan): Loans = Loans(
        loanId = loan.id.value,
        personName = loan.personName,
        personKey = loan.personKey,
        principal = loan.principal.cents,
        interestBps = 0L,
        totalDue = loan.totalDue.cents,
        note = "Almuerzo",
        lentAt = "2026-12-20T13:45:00",
        createdAt = splitAt.toEpochMilliseconds(),
        updatedAt = splitAt.toEpochMilliseconds(),
        userId = null,
        deletedAt = null,
        syncState = "Pending",
        direction = "Lent",
    )

    private class MovableClock(var instant: Instant) : Clock {
        override fun now(): Instant = instant
    }

    private companion object {
        val savedAt: Instant = Instant.parse("2026-12-20T18:50:00Z")
        val splitAt: Instant = Instant.parse("2026-12-27T15:00:00Z")

        val lunch: Transaction = Transaction(
            transactionId = TransactionId("lunch"),
            type = TransactionType.Spend,
            amount = Money(8_000L),
            description = "Almuerzo",
            occurredAt = LocalDateTime(2026, Month.DECEMBER, 20, 13, 45),
            accountId = AccountId("yape"),
            categoryId = null,
        )
        val lunchInsert: TransactionInsert = TransactionInsert(
            type = lunch.type,
            amount = lunch.amount,
            description = lunch.description,
            categoryId = lunch.categoryId,
            occurredAt = lunch.occurredAt,
            accountId = lunch.accountId,
        )
        val asSaved: TransactionUpdate = TransactionUpdate(
            type = lunch.type,
            amount = lunch.amount,
            description = lunch.description,
            accountId = lunch.accountId,
            categoryId = lunch.categoryId,
            occurredAt = lunch.occurredAt,
        )
        val anasLoan: Loan = loanTo(id = "loan-ana", name = "Ana", key = "ana")
        val betosLoan: Loan = loanTo(id = "loan-beto", name = "Beto", key = "beto")

        fun loanTo(id: String, name: String, key: String): Loan = Loan(
            id = LoanId(id),
            personName = name,
            personKey = key,
            principal = Money(2_000L),
            interestBps = 0,
            totalDue = Money(2_000L),
            note = "Almuerzo",
            lentAt = lunch.occurredAt,
        )
    }
}
