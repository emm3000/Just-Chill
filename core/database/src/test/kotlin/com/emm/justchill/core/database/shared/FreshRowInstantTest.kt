package com.emm.justchill.core.database.shared

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.Accounts
import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.Monthly_limits
import com.emm.justchill.core.database.Transactions
import com.emm.justchill.core.database.account.AccountLocalDataSource
import com.emm.justchill.core.database.category.CategoryLocalDataSource
import com.emm.justchill.core.database.limit.MonthlyLimitLocalDataSource
import com.emm.justchill.core.database.loan.LoanLocalDataSource
import com.emm.justchill.core.database.loan.LoanPaymentLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionLocalDataSource
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class FreshRowInstantTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: JustChillDatabase

    private val clockMovingOnEveryRead: Clock = object : Clock {

        private var reads: Long = 0L

        override fun now(): Instant = Instant.fromEpochMilliseconds(1_000L + reads++)
    }

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        db = JustChillDatabase(driver)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `a new account is not born edited`() = runTest {
        AccountLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined), clockMovingOnEveryRead).create(
            AccountUpsert(AccountId("account-1"), "BCP"),
        )

        val row: Accounts = db.accountsQueries.all().executeAsList().single()
        assertEquals(row.createdAt, row.updatedAt)
    }

    @Test
    fun `a new category is not born edited`() = runTest {
        CategoryLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined), clockMovingOnEveryRead).create(
            CategoryUpsert(CategoryId("category-1"), "Comida", "food", "orange", CategoryType.Spend),
        )

        val row: Categories = db.categoriesQueries.all().executeAsList().single()
        assertEquals(row.createdAt, row.updatedAt)
    }

    @Test
    fun `a new movement is not born edited`() = runTest {
        TransactionLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined), clockMovingOnEveryRead).create(
            transactionId = "transaction-1",
            transactionInsert = TransactionInsert(
                type = TransactionType.Spend,
                amount = Money(4_550L),
                description = "Almuerzo",
                categoryId = null,
                occurredAt = noon,
                accountId = AccountId("account-1"),
            ),
        )

        val row: Transactions = db.transactionsQueries.all().executeAsList().single()
        assertEquals(row.createdAt, row.updatedAt)
    }

    @Test
    fun `a new loan is not born edited`() = runTest {
        LoanLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined), clockMovingOnEveryRead).create(
            Loan(
                id = LoanId("loan-1"),
                personName = "Ana",
                personKey = "ana",
                principal = Money(10_000L),
                interestBps = 0,
                totalDue = Money(10_000L),
                note = "",
                lentAt = noon,
            ),
        )

        val row: Loans = db.loansQueries.all().executeAsList().single()
        assertEquals(row.createdAt, row.updatedAt)
    }

    @Test
    fun `a new loan payment is not born edited`() = runTest {
        LoanPaymentLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined), clockMovingOnEveryRead).create(
            LoanPayment(
                id = LoanPaymentId("payment-1"),
                loanId = LoanId("loan-1"),
                amount = Money(4_000L),
                method = PaymentMethod.Cash,
                paidAt = noon,
                note = "",
            ),
        )

        val row: Loan_payments = db.loan_paymentsQueries.all().executeAsList().single()
        assertEquals(row.createdAt, row.updatedAt)
    }

    @Test
    fun `a new monthly limit is not born edited`() = runTest {
        MonthlyLimitLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined), clockMovingOnEveryRead)
            .replaceFromMonthOn(MonthlyLimit(YearMonth(2026, Month.DECEMBER), Money(150_000L)))

        val row: Monthly_limits = db.monthly_limitsQueries.all().executeAsList().single()
        assertEquals(row.createdAt, row.updatedAt)
    }

    private companion object {
        val noon: LocalDateTime = LocalDateTime.parse("2026-08-10T12:00:00")
    }
}
