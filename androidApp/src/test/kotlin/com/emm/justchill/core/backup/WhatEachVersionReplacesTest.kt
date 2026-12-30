package com.emm.justchill.core.backup

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.recurring.Frequency
import com.emm.justchill.core.domain.recurring.RecurringMovement
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.RecurringMovementId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.inMemorySqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import org.junit.runners.Parameterized.Parameters
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

@RunWith(Parameterized::class)
class WhatEachVersionReplacesTest(
    version: Int,
    private val staysOnPhone: Set<String>,
    private val comesFromFile: Set<String>,
) {

    private val file: String = frozenFileOf(version)

    private var now: Instant = Instant.parse("2026-12-20T15:00:00Z")
    private val movingClock: Clock = object : Clock {
        override fun now(): Instant = now
    }
    private val driver: SqlDriver = inMemorySqliteDriver()
    private val database = JustChillDatabase(driver)
    private val store = SqlDelightSnapshotStore(LedgerDatabase(database, Dispatchers.Unconfined), movingClock)
    private val backups = FileCopies(store)

    @Before
    fun fillThePhone() {
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        runBlocking { store.replaceAllWith(PHONE) }
        now = Instant.parse("2026-12-28T15:00:00Z")
    }

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `only the rows the file cannot carry keep every column`() = runTest {
        val before: Set<List<String?>> = everyRow()

        backups.restore(file)

        val untouched: Set<List<String?>> = before intersect everyRow()
        assertEquals(staysOnPhone, untouched.map { columns -> columns.first() }.toSet())
    }

    @Test
    fun `the rows the file carries take the place of the ones on the phone`() = runTest {
        backups.restore(file)

        assertEquals(staysOnPhone + comesFromFile, liveIds())
    }

    private fun everyRow(): Set<List<String?>> = driver.everyLedgerRow().values.flatten().toSet()

    private fun liveIds(): Set<String> =
        database.recurring_movementsQueries.selectAllLive().executeAsList().map { it.id }.toSet() +
            database.loansQueries.all().executeAsList().map { it.loanId } +
            database.loan_paymentsQueries.all().executeAsList().map { it.paymentId } +
            database.monthly_limitsQueries.all().executeAsList().map { it.month }

    companion object {
        private val RECURRING: Set<String> = setOf("recurring-on-phone")
        private val LENT: Set<String> = setOf("lent-on-phone", "payment-of-lent")
        private val BORROWED: Set<String> = setOf("borrowed-on-phone", "payment-of-borrowed")
        private val LIMITS: Set<String> = setOf("2026-10", "2026-12")

        @JvmStatic
        @Parameters(name = "version {0}")
        fun versions(): List<Array<Any>> = listOf(
            arrayOf(1, RECURRING + LENT + BORROWED + LIMITS, emptySet<String>()),
            arrayOf(2, RECURRING + LENT + BORROWED + LIMITS, emptySet<String>()),
            arrayOf(3, LENT + BORROWED + LIMITS, setOf("rec-1", "rec-2")),
            arrayOf(4, BORROWED + LIMITS, setOf("rec-1", "loan-1", "pay-1")),
            arrayOf(5, BORROWED, setOf("rec-1", "loan-1", "pay-1", "2026-05", "2026-07")),
            arrayOf(
                6,
                emptySet<String>(),
                setOf("rec-1", "loan-1", "pay-1", "loan-2", "pay-2", "2026-05", "2026-07"),
            ),
        )

        private val NOON: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0)
        private val BANK: Account = Account(AccountId("acc-1"), "BCP")
        private val FOOD: Category = Category(CategoryId("cat-spend"), "Comida", "food", "red", CategoryType.Spend)

        private val PHONE: LocalSnapshot = LocalSnapshot(
            accounts = listOf(BANK),
            categories = listOf(FOOD),
            transactions = emptyList(),
            recurringMovements = listOf(
                RecurringMovement(
                    id = RecurringMovementId("recurring-on-phone"),
                    name = "Alquiler",
                    type = TransactionType.Spend,
                    amount = Money(120_000L),
                    description = "",
                    categoryId = FOOD.categoryId,
                    accountId = BANK.accountId,
                    frequency = Frequency.Monthly,
                    dayOfMonth = 5,
                    isActive = true,
                    lastConfirmedPeriod = null,
                    createdAt = 1L,
                ),
            ),
            loanDirections = LoanDirection.entries.toSet(),
            loans = listOf(
                debt("lent-on-phone", LoanDirection.Lent),
                debt("borrowed-on-phone", LoanDirection.Borrowed),
            ),
            loanPayments = listOf(
                payment("payment-of-lent", "lent-on-phone"),
                payment("payment-of-borrowed", "borrowed-on-phone"),
            ),
            monthlyLimits = listOf(
                MonthlyLimit(YearMonth(2026, Month.OCTOBER), Money(150_000L)),
                MonthlyLimit(YearMonth(2026, Month.DECEMBER), amount = null),
            ),
        )

        private fun debt(id: String, direction: LoanDirection): Loan =
            Loan(LoanId(id), "Ana", "ana", Money(10_000L), 0, Money(10_000L), "", NOON, direction)

        private fun payment(id: String, debtId: String): LoanPayment =
            LoanPayment(LoanPaymentId(id), LoanId(debtId), Money(4_000L), PaymentMethod.Cash, NOON, "")
    }
}
