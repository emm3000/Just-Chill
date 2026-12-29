package com.emm.justchill.core.database.limit

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.shared.refuseInsertsInto
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.limit.RemoveMonthlyLimitUseCase
import com.emm.justchill.core.domain.limit.SetMonthlyLimitUseCase
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class MonthlyLimitHistoryTest {

    private val october: YearMonth = YearMonth(2026, Month.OCTOBER)
    private val november: YearMonth = YearMonth(2026, Month.NOVEMBER)
    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)
    private val january: YearMonth = YearMonth(2027, Month.JANUARY)

    private val limaZone: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val phoneClock = MovableClock(limaZone)

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var limits: MonthlyLimitRepository
    private lateinit var setMonthlyLimit: SetMonthlyLimitUseCase
    private lateinit var removeMonthlyLimit: RemoveMonthlyLimitUseCase

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        limits = DefaultMonthlyLimitRepository(
            MonthlyLimitLocalDataSource(LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined), phoneClock),
        )
        setMonthlyLimit = SetMonthlyLimitUseCase(limits, phoneClock, limaZone)
        removeMonthlyLimit = RemoveMonthlyLimitUseCase(limits, phoneClock, limaZone)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `a month before the first limit has none`() = runTest {
        setIn(november, LOW)

        assertNull(limitOf(october))
    }

    @Test
    fun `a limit holds in the months after the one that set it`() = runTest {
        setIn(november, LOW)

        assertEquals(LOW, limitOf(january))
    }

    @Test
    fun `a closed month keeps the limit it had when a later month changes it`() = runTest {
        setIn(november, LOW)

        setIn(december, HIGH)

        assertEquals(LOW, limitOf(november))
    }

    @Test
    fun `a change holds from its own month`() = runTest {
        setIn(november, LOW)

        setIn(december, HIGH)

        assertEquals(HIGH, limitOf(december))
    }

    @Test
    fun `the second change in a month replaces the first`() = runTest {
        setIn(november, LOW)

        setIn(november, HIGH)

        assertEquals(HIGH, limitOf(november))
    }

    @Test
    fun `a removed limit is gone from the month that removed it`() = runTest {
        setIn(november, LOW)

        removeIn(december)

        assertNull(limitOf(december))
    }

    @Test
    fun `a closed month keeps its limit when a later month removes it`() = runTest {
        setIn(november, LOW)

        removeIn(december)

        assertEquals(LOW, limitOf(november))
    }

    @Test
    fun `a limit set and removed in one month never held`() = runTest {
        setIn(november, LOW)

        removeIn(november)

        assertNull(limitOf(november))
    }

    @Test
    fun `setting a limit once the clock moved back deletes the one of a later month`() = runTest {
        setIn(january, HIGH)

        setIn(november, LOW)

        assertEquals(LOW, limitOf(january))
    }

    @Test
    fun `removing the limit once the clock moved back deletes the one of a later month`() = runTest {
        setIn(january, HIGH)

        removeIn(november)

        assertNull(limitOf(january))
    }

    @Test
    fun `a limit that cannot be written deletes none of a later month`() = runTest {
        setIn(january, HIGH)
        driver.refuseInsertsInto("monthly_limits")

        assertFailsWith<DomainException> { setIn(november, LOW) }

        assertEquals(HIGH, limitOf(january))
    }

    @Test
    fun `a month whose limit was deleted takes a new one`() = runTest {
        setIn(january, HIGH)
        setIn(november, LOW)

        setIn(january, HIGH)

        assertEquals(HIGH, limitOf(january))
    }

    @Test
    fun `whoever never set a limit has never had one`() = runTest {
        assertFalse(limits.hasEverBeenSet().first())
    }

    @Test
    fun `whoever removed the only limit in its own month has had one`() = runTest {
        setIn(november, LOW)

        removeIn(november)

        assertTrue(limits.hasEverBeenSet().first())
    }

    @Test
    fun `an observed month emits its new limit`() = runTest {
        val observed: Channel<Money?> = Channel(Channel.UNLIMITED)
        backgroundScope.launch { limits.inForceIn(november).collect(observed::send) }
        val beforeTheChange: Money? = observed.receive()

        setIn(november, LOW)

        assertEquals(listOf(null, LOW), listOf(beforeTheChange, observed.receive()))
    }

    private suspend fun setIn(month: YearMonth, amount: Money) {
        phoneClock.moveTo(month)
        setMonthlyLimit(amount)
    }

    private suspend fun removeIn(month: YearMonth) {
        phoneClock.moveTo(month)
        removeMonthlyLimit()
    }

    private suspend fun limitOf(month: YearMonth): Money? = limits.inForceIn(month).first()

    private class MovableClock(private val zone: TimeZone) : Clock {

        private var instant: Instant = Instant.fromEpochMilliseconds(0L)

        fun moveTo(month: YearMonth) {
            instant = LocalDate(month.year, month.month, 15).atStartOfDayIn(zone)
        }

        override fun now(): Instant = instant
    }

    private companion object {
        val LOW: Money = Money(150_000L)
        val HIGH: Money = Money(200_000L)
    }
}
