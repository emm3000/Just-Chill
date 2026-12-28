package com.emm.justchill.core.database

import app.cash.sqldelight.Query
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame

private const val SLOW_SCREEN_MILLIS: Long = 100L

class LedgerDatabaseTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: JustChillDatabase
    private lateinit var ioThread: Thread
    private lateinit var io: ExecutorCoroutineDispatcher

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        database = JustChillDatabase(driver)
        io = Executors.newSingleThreadExecutor { work: Runnable -> Thread(work).also { ioThread = it } }
            .asCoroutineDispatcher()
    }

    @After
    fun tearDown() {
        io.close()
        driver.close()
    }

    @Test
    fun `the rows of an observed query are mapped on the injected dispatcher`() = runTest {
        val mapping: Thread = LedgerDatabase(database, io)
            .observe({ accountsQueries.all() }) { rows: Query<Accounts> ->
                rows.executeAsList()
                Thread.currentThread()
            }
            .first()

        assertSame(ioThread, mapping)
    }

    @Test
    fun `a single read runs on the injected dispatcher`() = runTest {
        val reading: Thread = LedgerDatabase(database, io).onIo {
            accountsQueries.all().executeAsList()
            Thread.currentThread()
        }

        assertSame(ioThread, reading)
    }

    @Test
    fun `a slow collector gets the ledger as it is, not every state it went through`() = runTest {
        val ledger = LedgerDatabase(database, StandardTestDispatcher(testScheduler))
        val seen: MutableList<Int> = mutableListOf()
        backgroundScope.launch {
            ledger.accountCount().collect { count: Int ->
                seen += count
                delay(SLOW_SCREEN_MILLIS)
            }
        }
        runCurrent()

        listOf("cash", "yape", "bank").forEach { id: String ->
            ledger.onIo { insertAccount(id) }
            runCurrent()
        }
        advanceTimeBy(SLOW_SCREEN_MILLIS * 10)

        assertEquals(listOf(0, 3), seen)
    }

    @Test
    fun `a failure while mapping reaches the catch of the read`() = runTest {
        val failure = IllegalStateException("unreadable row")
        val rows: Flow<Nothing> = LedgerDatabase(database, io)
            .observe({ accountsQueries.all() }) { _: Query<Accounts> -> throw failure }

        val told: DomainException.Unknown = assertFailsWith { rows.catchAsDomainException().first() }

        assertEquals(failure.message, told.cause?.message)
    }

    @Test
    fun `a cancelled read stays a cancellation`() = runTest {
        val busyIo = BusyDispatcher()
        val endings: MutableList<Throwable> = mutableListOf()
        val reading: Job = launch {
            runCatching { LedgerDatabase(database, busyIo).accountCount().catchAsDomainException().first() }
                .onFailure(endings::add)
        }
        runCurrent()

        reading.cancel()
        busyIo.catchUp()
        runCurrent()

        assertIs<CancellationException>(endings.single())
    }

    private fun LedgerDatabase.accountCount(): Flow<Int> =
        observe({ accountsQueries.all() }) { rows: Query<Accounts> -> rows.executeAsList().size }

    private fun JustChillDatabase.insertAccount(id: String) {
        accountsQueries.insert(id, name = id, type = "Cash", currency = "PEN", updatedAt = 1L, createdAt = 1L)
    }
}

private class BusyDispatcher : CoroutineDispatcher() {

    private val waiting: MutableList<Runnable> = mutableListOf()

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        waiting += block
    }

    fun catchUp() {
        waiting.forEach(Runnable::run)
    }
}
