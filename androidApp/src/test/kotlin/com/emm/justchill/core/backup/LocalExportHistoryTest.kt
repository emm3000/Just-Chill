package com.emm.justchill.core.backup

import android.content.SharedPreferences
import androidx.core.content.edit
import com.emm.justchill.core.phonePreferences
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class LocalExportHistoryTest {

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")

    private val phone: SharedPreferences = phonePreferences()

    private val august28 = LocalDate(2026, 8, 28)

    private fun writingAt(now: String): LocalExportHistory = LocalExportHistory(
        preferences = phone,
        clock = object : Clock {
            override fun now(): Instant = Instant.parse(now)
        },
        timeZone = lima,
    )

    @Test
    fun `never exported reads as null, not as zero days`() {
        assertNull(writingAt("2026-08-28T15:00:00Z").daysSinceLastExport(august28))
    }

    @Test
    fun `an export this install already recorded is still found`() {
        val exportedAt: Long = Instant.parse("2026-08-25T15:00:00Z").toEpochMilliseconds()
        phone.edit { putLong("last_local_export_at", exportedAt) }

        assertEquals(3, writingAt("2026-08-28T15:00:00Z").daysSinceLastExport(august28))
    }

    @Test
    fun `an export recorded today is zero days old`() {
        writingAt("2026-08-28T15:00:00Z").recordExport()

        assertEquals(0, writingAt("2026-08-28T23:00:00Z").daysSinceLastExport(august28))
    }

    @Test
    fun `one stored export keeps ageing as the day it is measured against moves`() {
        writingAt("2026-08-28T15:00:00Z").recordExport()
        val history: LocalExportHistory = writingAt("2026-08-28T15:00:00Z")

        assertEquals(0, history.daysSinceLastExport(august28))
        assertEquals(1, history.daysSinceLastExport(LocalDate(2026, 8, 29)))
        assertEquals(2, history.daysSinceLastExport(LocalDate(2026, 8, 30)))
    }

    @Test
    fun `the stored instant lands on its own day in the injected zone, not in UTC`() {
        val eveningOfThe27thInLima: String = "2026-08-28T01:00:00Z"
        writingAt(eveningOfThe27thInLima).recordExport()

        assertEquals(1, writingAt("2026-08-28T15:00:00Z").daysSinceLastExport(august28))
    }

    @Test
    fun `an export three days back reads as three`() {
        writingAt("2026-08-25T15:00:00Z").recordExport()

        assertEquals(3, writingAt("2026-08-28T15:00:00Z").daysSinceLastExport(august28))
    }

    @Test
    fun `a day earlier than the export never reports a negative age`() {
        writingAt("2026-08-28T15:00:00Z").recordExport()

        assertEquals(0, writingAt("2026-08-28T15:00:00Z").daysSinceLastExport(LocalDate(2026, 8, 20)))
    }

    @Test
    fun `recording again replaces the previous export`() {
        writingAt("2026-08-20T15:00:00Z").recordExport()
        writingAt("2026-08-27T15:00:00Z").recordExport()

        assertEquals(1, writingAt("2026-08-28T15:00:00Z").daysSinceLastExport(august28))
    }
}
