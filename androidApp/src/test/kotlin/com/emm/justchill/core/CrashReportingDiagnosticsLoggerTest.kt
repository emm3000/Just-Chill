package com.emm.justchill.core

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Test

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
}
