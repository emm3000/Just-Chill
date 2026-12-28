package com.emm.justchill.core.domain.time

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ClockTodayFlowTest {

    private class MovingClock(private val start: Instant, private val scheduler: TestCoroutineScheduler) : Clock {

        var sleptWhileDelayWasFrozen: Duration = Duration.ZERO

        var reads: Int = 0
            private set

        override fun now(): Instant {
            reads++
            return start + scheduler.currentTime.milliseconds + sleptWhileDelayWasFrozen
        }
    }

    @Test
    fun `emits today immediately on collection`() = runTest {
        val clock = MovingClock(Instant.parse("2026-08-15T12:00:00Z"), testScheduler)
        val todayFlow = ClockTodayFlow(clock, TimeZone.UTC, emptyFlow())
        val dates = mutableListOf<LocalDate>()

        backgroundScope.launch { todayFlow().collect { dates += it } }
        runCurrent()

        assertEquals(listOf(LocalDate(2026, 8, 15)), dates)
    }

    @Test
    fun `nothing wakes the flow between one day boundary and the next`() = runTest {
        val clock = MovingClock(Instant.parse("2026-08-15T12:00:00Z"), testScheduler)
        val todayFlow = ClockTodayFlow(clock, TimeZone.UTC, emptyFlow())

        backgroundScope.launch { todayFlow().collect { } }
        runCurrent()
        assertEquals(1, clock.reads, "one read, for the date it just emitted")

        advanceTimeBy(12.hours - 1.seconds)

        assertEquals(
            1,
            clock.reads,
            "a poll re-reads the clock without emitting, so the reads are what may not grow before the day boundary",
        )
    }

    @Test
    fun `re-emits exactly at the next local midnight, not before`() = runTest {
        val clock = MovingClock(Instant.parse("2026-08-15T12:00:00Z"), testScheduler)
        val todayFlow = ClockTodayFlow(clock, TimeZone.UTC, emptyFlow())
        val dates = mutableListOf<LocalDate>()

        backgroundScope.launch { todayFlow().collect { dates += it } }
        runCurrent()
        assertEquals(listOf(LocalDate(2026, 8, 15)), dates)

        advanceTimeBy(12.hours - 1.seconds)
        assertEquals(listOf(LocalDate(2026, 8, 15)), dates, "midnight has not arrived yet")

        advanceTimeBy(2.seconds)

        assertEquals(listOf(LocalDate(2026, 8, 15), LocalDate(2026, 8, 16)), dates)
    }

    @Test
    fun `the emitted date is read in the injected zone, not the device default`() = runTest {
        val clockOnTwoDatesAtOnce = MovingClock(Instant.parse("2026-09-01T02:00:00Z"), testScheduler)
        val lima = ClockTodayFlow(clockOnTwoDatesAtOnce, UtcOffset(hours = -5).asTimeZone(), emptyFlow())
        val utc = ClockTodayFlow(clockOnTwoDatesAtOnce, UtcOffset(hours = 0).asTimeZone(), emptyFlow())
        val limaDates = mutableListOf<LocalDate>()
        val utcDates = mutableListOf<LocalDate>()

        backgroundScope.launch { lima().collect { limaDates += it } }
        backgroundScope.launch { utc().collect { utcDates += it } }
        runCurrent()

        assertEquals(listOf(LocalDate(2026, 8, 31)), limaDates)
        assertEquals(listOf(LocalDate(2026, 9, 1)), utcDates)
    }

    @Test
    fun `a day whose local midnight is not 24h after the previous one still lands on the right date`() = runTest {
        val laZone: TimeZone = TimeZoneContext.System.get("America/Los_Angeles")
        val startOfThe23HourDay: Instant = LocalDate(2026, 3, 8).atStartOfDayIn(laZone)
        val clock = MovingClock(startOfThe23HourDay, testScheduler)
        val todayFlow = ClockTodayFlow(clock, laZone, emptyFlow())
        val dates = mutableListOf<LocalDate>()

        backgroundScope.launch { todayFlow().collect { dates += it } }
        runCurrent()
        assertEquals(listOf(LocalDate(2026, 3, 8)), dates)

        advanceTimeBy(23.hours - 1.seconds)
        assertEquals(listOf(LocalDate(2026, 3, 8)), dates, "23h have not yet passed in Los Angeles")

        advanceTimeBy(2.seconds)

        assertEquals(listOf(LocalDate(2026, 3, 8), LocalDate(2026, 3, 9)), dates)
    }

    @Test
    fun `a foreground resume delivers the date the midnight wake has not fired for yet`() = runTest {
        val resumes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val clock = MovingClock(Instant.parse("2026-08-15T12:00:00Z"), testScheduler)
        val todayFlow = ClockTodayFlow(clock, TimeZone.UTC, resumes)
        val dates = mutableListOf<LocalDate>()

        backgroundScope.launch { todayFlow().collect { dates += it } }
        runCurrent()
        assertEquals(listOf(LocalDate(2026, 8, 15)), dates)

        clock.sleptWhileDelayWasFrozen = 13.hours
        resumes.emit(Unit)
        runCurrent()

        assertEquals(listOf(LocalDate(2026, 8, 15), LocalDate(2026, 8, 16)), dates)
    }
}
