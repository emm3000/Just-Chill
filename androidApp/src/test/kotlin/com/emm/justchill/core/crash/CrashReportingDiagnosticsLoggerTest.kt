package com.emm.justchill.core.crash

import android.util.Log
import com.emm.justchill.core.domain.shared.error.DomainException
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

class CrashReportingDiagnosticsLoggerTest {

    @Before
    fun setUp() {
        mockkStatic(Log::class, FirebaseCrashlytics::class)
        every { Log.w(any(), any<String>(), any()) } returns 0
    }

    @After
    fun tearDown() {
        unmockkStatic(Log::class, FirebaseCrashlytics::class)
    }

    @Test
    fun `a Crashlytics that never initialised costs the report, never the caller`() {
        every { FirebaseCrashlytics.getInstance() } throws IllegalStateException("FirebaseApp is not initialized")
        val cause = IllegalArgumentException("bad payload")

        CrashReportingDiagnosticsLogger().warn("backup cycle failed", cause)

        verify(exactly = 1) { Log.w(any(), "backup cycle failed", cause) }
    }

    @Test
    fun `a failure is recorded without its message`() {
        val recorded: List<Throwable> = recordedByCrashlytics()

        CrashReportingDiagnosticsLogger().warn("backup cycle failed", IllegalArgumentException("S/ 1,234.50 for Ana"))

        assertEquals("java.lang.IllegalArgumentException", recorded.single().message)
    }

    @Test
    fun `a failure two places report is recorded once`() {
        val recorded: List<Throwable> = recordedByCrashlytics()
        val logger = CrashReportingDiagnosticsLogger()
        val failure = IllegalArgumentException("bad payload")

        logger.warn("Account deletion failed at step: remote delete", failure)
        logger.warn("a ViewModel caught a defect", DomainException.Unknown(failure))

        assertEquals(1, recorded.size)
    }

    @Test
    fun `two failures alike are recorded apart`() {
        val recorded: List<Throwable> = recordedByCrashlytics()
        val logger = CrashReportingDiagnosticsLogger()

        repeat(2) { logger.warn("backup cycle failed", IllegalArgumentException("bad payload")) }

        assertEquals(2, recorded.size)
    }

    private fun recordedByCrashlytics(): List<Throwable> {
        val recorded: MutableList<Throwable> = mutableListOf()
        val crashlytics: FirebaseCrashlytics = mockk(relaxed = true)
        every { crashlytics.recordException(capture(recorded)) } just Runs
        every { FirebaseCrashlytics.getInstance() } returns crashlytics
        return recorded
    }
}
