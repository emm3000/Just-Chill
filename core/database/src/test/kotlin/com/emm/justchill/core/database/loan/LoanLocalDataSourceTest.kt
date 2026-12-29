package com.emm.justchill.core.database.loan

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Clock
import kotlin.time.Instant

class LoanLocalDataSourceTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: JustChillDatabase
    private lateinit var localDataSource: LoanLocalDataSource

    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-08-21T09:00:00Z")
    }

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        db = JustChillDatabase(driver)
        localDataSource = LoanLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined), clock)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `create round-trips every field through byId`() = runTest {
        val loan = loan()

        localDataSource.create(loan)

        val byIdResult = localDataSource.byId(loan.id.value).first()

        assertNotNull(byIdResult)
        assertLoanFields(loan, byIdResult)
    }

    @Test
    fun `update changes the fields it should and byId reflects it`() = runTest {
        localDataSource.create(loan())

        val updated = loan(
            personName = "Beto",
            personKey = "beto",
            principal = 200_000L,
            interestBps = 500,
            totalDue = 210_000L,
            note = "Pagará en dos partes",
            lentAt = "2026-08-15T09:30:00",
        )
        localDataSource.update(updated)

        val result = localDataSource.byId(updated.id.value).first()

        assertNotNull(result)
        assertLoanFields(updated, result)
    }

    private fun assertLoanFields(expected: Loan, actual: Loan) {
        assertEquals(expected.personName, actual.personName)
        assertEquals(expected.personKey, actual.personKey)
        assertEquals(expected.principal, actual.principal)
        assertEquals(expected.interestBps, actual.interestBps)
        assertEquals(expected.totalDue, actual.totalDue)
        assertEquals(expected.note, actual.note)
        assertEquals(expected.lentAt, actual.lentAt)
    }

    private fun loan(
        loanId: String = "loan-1",
        personName: String = "Ana",
        personKey: String = "ana",
        principal: Long = 100_000L,
        interestBps: Int = 250,
        totalDue: Long = 102_500L,
        note: String = "Prestamo para el alquiler",
        lentAt: String = "2026-08-10T12:00:00",
    ) = Loan(
        id = LoanId(loanId),
        personName = personName,
        personKey = personKey,
        principal = Money(principal),
        interestBps = interestBps,
        totalDue = Money(totalDue),
        note = note,
        lentAt = LocalDateTime.parse(lentAt),
    )
}
