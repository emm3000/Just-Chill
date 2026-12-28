package com.emm.justchill.core.backup

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.loan.DefaultLoanPaymentRepository
import com.emm.justchill.core.database.loan.DefaultLoanRepository
import com.emm.justchill.core.database.loan.LoanLocalDataSource
import com.emm.justchill.core.database.loan.LoanPaymentLocalDataSource
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.inMemorySqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

class BackupLoanDirectionTest {

    private val phoneClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }

    private lateinit var driver: SqlDriver
    private lateinit var loans: LoanRepository
    private lateinit var payments: LoanPaymentRepository
    private lateinit var backups: DefaultBackupRepository

    @Before
    fun setUp() {
        driver = inMemorySqliteDriver()
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        val database = JustChillDatabase(driver)
        loans = DefaultLoanRepository(LoanLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined), phoneClock))
        payments = DefaultLoanPaymentRepository(
            LoanPaymentLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined), phoneClock),
        )
        backups = DefaultBackupRepository(
            SqlDelightSnapshotStore(LedgerDatabase(database, Dispatchers.Unconfined), phoneClock),
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `a version 1 file leaves both directions alone`() = runTest {
        assertBothDirectionsSurvive("""{"schemaVersion":1,$BASE}""")
    }

    @Test
    fun `a version 2 file leaves both directions alone`() = runTest {
        assertBothDirectionsSurvive("""{"schemaVersion":2,$BASE}""")
    }

    @Test
    fun `a version 3 file leaves both directions alone`() = runTest {
        assertBothDirectionsSurvive("""{"schemaVersion":3,$BASE,"recurringMovements":[]}""")
    }

    @Test
    fun `a version 4 file replaces only what was lent`() = runTest {
        assertOnlyLentIsReplaced(V4_FILE)
    }

    @Test
    fun `a version 5 file replaces only what was lent`() = runTest {
        assertOnlyLentIsReplaced(V5_FILE)
    }

    @Test
    fun `a version 6 file replaces both directions`() = runTest {
        saveBothDirections()

        backups.importFromJson(v6File(direction = "\"Borrowed\""))

        assertEquals(
            listOf(null, null, LoanDirection.Borrowed),
            listOf(directionOf(LENT.id), directionOf(BORROWED.id), directionOf(IN_FILE)),
        )
        assertEquals(
            listOf(emptyList(), emptyList(), listOf("payment-in-file")),
            listOf(paymentsOf(LENT.id), paymentsOf(BORROWED.id), paymentsOf(IN_FILE)),
        )
    }

    @Test
    fun `a version 6 file with an unknown direction is refused as corrupt`() = runTest {
        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(v6File(direction = "\"Gifted\"")))
    }

    @Test
    fun `a version 6 file with a direction in lower case is refused as corrupt`() = runTest {
        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(v6File(direction = "\"lent\"")))
    }

    @Test
    fun `a version 6 file with a null direction is refused as corrupt`() = runTest {
        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(v6File(direction = "null")))
    }

    @Test
    fun `a version 6 file without a direction is refused as corrupt`() = runTest {
        val file: String = V5_FILE.replace("\"schemaVersion\":5", "\"schemaVersion\":6")

        assertEquals(ValidationCode.BackupFileInvalid, refusalOf(file))
    }

    @Test
    fun `a file refused for its direction leaves the loans on the device alone`() = runTest {
        saveBothDirections()

        refusalOf(v6File(direction = "\"Gifted\""))

        assertEquals(
            listOf(LoanDirection.Lent, LoanDirection.Borrowed, null),
            listOf(directionOf(LENT.id), directionOf(BORROWED.id), directionOf(IN_FILE)),
        )
    }

    private suspend fun assertBothDirectionsSurvive(file: String) {
        saveBothDirections()

        backups.importFromJson(file)

        assertEquals(listOf(LENT, BORROWED), listOf(loans.byId(LENT.id).first(), loans.byId(BORROWED.id).first()))
        assertEquals(
            listOf(listOf("payment-of-lent"), listOf("payment-of-borrowed")),
            listOf(paymentsOf(LENT.id), paymentsOf(BORROWED.id)),
        )
    }

    private suspend fun assertOnlyLentIsReplaced(file: String) {
        saveBothDirections()

        backups.importFromJson(file)

        assertEquals(
            listOf(null, LoanDirection.Borrowed, LoanDirection.Lent),
            listOf(directionOf(LENT.id), directionOf(BORROWED.id), directionOf(IN_FILE)),
        )
        assertEquals(
            listOf(emptyList(), listOf("payment-of-borrowed"), listOf("payment-in-file")),
            listOf(paymentsOf(LENT.id), paymentsOf(BORROWED.id), paymentsOf(IN_FILE)),
        )
    }

    private suspend fun saveBothDirections() {
        listOf(LENT, BORROWED).forEach { loan: Loan ->
            loans.create(loan)
            payments.create(paymentOf(loan))
        }
    }

    private suspend fun refusalOf(file: String): ValidationCode =
        assertFailsWith<DomainException.ValidationError> { backups.importFromJson(file) }.code

    private suspend fun directionOf(id: LoanId): LoanDirection? = loans.byId(id).first()?.direction

    private suspend fun paymentsOf(id: LoanId): List<String> = payments.byLoan(id).first().map { it.id.value }

    private fun paymentOf(loan: Loan): LoanPayment = LoanPayment(
        id = LoanPaymentId("payment-of-${loan.id.value}"),
        loanId = loan.id,
        amount = Money(4_000L),
        method = PaymentMethod.Cash,
        paidAt = LocalDateTime(2026, Month.DECEMBER, 21, 12, 0),
        note = "",
    )

    private companion object {
        val IN_FILE: LoanId = LoanId("in-file")

        val LENT: Loan = Loan(
            id = LoanId("lent"),
            personName = "Ana",
            personKey = "ana",
            principal = Money(10_000L),
            interestBps = 0,
            totalDue = Money(10_000L),
            note = "",
            lentAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0),
            direction = LoanDirection.Lent,
        )
        val BORROWED: Loan = LENT.copy(id = LoanId("borrowed"), direction = LoanDirection.Borrowed)

        const val BASE: String = """"exportedAt":1785000000000,"appVersion":"2.6.0",""" +
            """"accounts":[],"categories":[],"transactions":[]"""
        const val LOAN_WITHOUT_DIRECTION: String = """"loanId":"in-file","personName":"Rosa","personKey":"rosa",""" +
            """"principalCents":8000,"interestBps":0,"totalDueCents":8000,"note":"","lentAt":"2026-08-05T20:15:00""""
        const val PAYMENTS: String = """"loanPayments":[{"paymentId":"payment-in-file","loanId":"in-file",""" +
            """"amountCents":3000,"method":"Cash","paidAt":"2026-08-13T08:00:00","note":""}]"""
        const val LEDGER: String = """$BASE,"recurringMovements":[],"loans":[{$LOAN_WITHOUT_DIRECTION}],$PAYMENTS"""

        const val V4_FILE: String = """{"schemaVersion":4,$LEDGER}"""
        const val V5_FILE: String = """{"schemaVersion":5,$LEDGER,"monthlyLimits":[]}"""

        fun v6File(direction: String): String =
            """{"schemaVersion":6,$BASE,"recurringMovements":[],"monthlyLimits":[],$PAYMENTS,""" +
                """"loans":[{$LOAN_WITHOUT_DIRECTION,"direction":$direction}]}"""
    }
}
