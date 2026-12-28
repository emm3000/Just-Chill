package com.emm.justchill.core.backup

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.limit.DefaultMonthlyLimitRepository
import com.emm.justchill.core.database.limit.MonthlyLimitLocalDataSource
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.inMemorySqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

class BackupMonthlyLimitTest {

    private val october: YearMonth = YearMonth(2026, Month.OCTOBER)
    private val november: YearMonth = YearMonth(2026, Month.NOVEMBER)
    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)

    private val phoneClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }

    private lateinit var driver: SqlDriver
    private lateinit var limits: MonthlyLimitRepository
    private lateinit var backups: DefaultBackupRepository

    @Before
    fun setUp() {
        driver = inMemorySqliteDriver()
        JustChillDatabase.Schema.create(driver)
        val database = JustChillDatabase(driver)
        limits = DefaultMonthlyLimitRepository(
            MonthlyLimitLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined), phoneClock),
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
    fun `a version 1 file leaves the limits on the device alone`() = runTest {
        assertLimitsSurvive(V1_FILE)
    }

    @Test
    fun `a version 2 file leaves the limits on the device alone`() = runTest {
        assertLimitsSurvive(V2_FILE)
    }

    @Test
    fun `a version 3 file leaves the limits on the device alone`() = runTest {
        assertLimitsSurvive(V3_FILE)
    }

    @Test
    fun `a version 4 file leaves the limits on the device alone`() = runTest {
        assertLimitsSurvive(V4_FILE)
    }

    @Test
    fun `a version 5 file replaces the limits on the device`() = runTest {
        limits.replaceFromMonthOn(MonthlyLimit(october, DEVICE_LIMIT))

        backups.importFromJson(V5_FILE)

        assertEquals(listOf(null, FILE_LIMIT, null), listOf(limitOf(october), limitOf(november), limitOf(december)))
    }

    @Test
    fun `a version 5 file with an empty section empties the limits on the device`() = runTest {
        limits.replaceFromMonthOn(MonthlyLimit(october, DEVICE_LIMIT))

        backups.importFromJson(v5File(limits = "[]"))

        assertNull(limitOf(december))
    }

    @Test
    fun `a version 5 file without its limits section is refused as corrupt`() = runTest {
        assertEquals(
            ValidationCode.BackupFileInvalid,
            refusalOf(V4_FILE.replace("\"schemaVersion\":4", "\"schemaVersion\":5")),
        )
    }

    @Test
    fun `a file one version newer than the app is refused`() = runTest {
        assertEquals(
            ValidationCode.BackupVersionUnsupported,
            refusalOf(V5_FILE.replace("\"schemaVersion\":5", "\"schemaVersion\":7")),
        )
    }

    @Test
    fun `a refused file leaves the limits on the device alone`() = runTest {
        limits.replaceFromMonthOn(MonthlyLimit(october, DEVICE_LIMIT))

        refusalOf(V5_FILE.replace("\"schemaVersion\":5", "\"schemaVersion\":7"))

        assertEquals(DEVICE_LIMIT, limitOf(october))
    }

    @Test
    fun `changing the limit is a local change`() = runTest {
        limits.replaceFromMonthOn(MonthlyLimit(december, DEVICE_LIMIT))

        assertEquals(phoneClock.now().toEpochMilliseconds(), backups.latestLocalChangeAt())
    }

    @Test
    fun `a limit whose month cannot be read is left out of the count`() = runTest {
        val stats: ImportStats = backups.importFromJson(
            v5File(limits = """[{"month":"2026-13","amountCents":100},{"month":"2026-11","amountCents":200}]"""),
        )

        assertEquals(1, stats.monthlyLimits)
    }

    private suspend fun assertLimitsSurvive(file: String) {
        limits.replaceFromMonthOn(MonthlyLimit(october, DEVICE_LIMIT))
        limits.replaceFromMonthOn(MonthlyLimit(december, amount = null))

        val stats: ImportStats = backups.importFromJson(file)

        assertEquals(0, stats.monthlyLimits)
        assertEquals(
            listOf(DEVICE_LIMIT, DEVICE_LIMIT, null),
            listOf(limitOf(october), limitOf(november), limitOf(december)),
        )
    }

    private suspend fun refusalOf(file: String): ValidationCode =
        assertFailsWith<DomainException.ValidationError> { backups.importFromJson(file) }.code

    private suspend fun limitOf(month: YearMonth): Money? = limits.inForceIn(month).first()

    private companion object {
        val DEVICE_LIMIT: Money = Money(150_000L)
        val FILE_LIMIT: Money = Money(200_000L)

        const val BASE: String = """"exportedAt":1785000000000,"appVersion":"2.6.0",""" +
            """"accounts":[],"categories":[],"transactions":[]"""
        const val BASE_WITH_LOANS: String = """$BASE,"recurringMovements":[],"loans":[],"loanPayments":[]"""

        const val V1_FILE: String = """{"schemaVersion":1,$BASE}"""
        const val V2_FILE: String = """{"schemaVersion":2,$BASE}"""
        const val V3_FILE: String = """{"schemaVersion":3,$BASE,"recurringMovements":[]}"""
        const val V4_FILE: String = """{"schemaVersion":4,$BASE_WITH_LOANS}"""
        val V5_FILE: String =
            v5File(limits = """[{"month":"2026-11","amountCents":200000},{"month":"2026-12","amountCents":null}]""")

        fun v5File(limits: String): String = """{"schemaVersion":5,$BASE_WITH_LOANS,"monthlyLimits":$limits}"""
    }
}
