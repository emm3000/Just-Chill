package com.emm.justchill.core

import android.content.Context
import android.content.SharedPreferences
import com.emm.justchill.core.di.durableSettingsQualifier
import com.emm.justchill.core.platform.DeviceTimeSource
import com.russhwolf.settings.Settings
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.TimeSource

class AndroidPlatformModuleTest {

    @Test
    fun `the preferences this install already wrote are still the ones the app reads`() {
        val installed: SharedPreferences = mockk {
            every { getBoolean("first_launch_seen", any()) } returns true
        }
        val context: Context = mockk(relaxed = true) {
            every { getSharedPreferences("justchill_prefs", Context.MODE_PRIVATE) } returns installed
        }
        val koin: Koin = koinApplication {
            androidContext(context)
            modules(androidPlatformModule)
        }.koin

        try {
            assertTrue(koin.get<Settings>().getBoolean("first_launch_seen", false))
        } finally {
            koin.close()
        }
    }

    @Test
    fun `a durable preference is on disk, in the file that stays, by the time the call returns`() {
        val editor: SharedPreferences.Editor = mockk {
            every { putString("phone", "a1") } returns this@mockk
            every { commit() } returns true
            every { apply() } just Runs
        }
        val installed: SharedPreferences = mockk {
            every { edit() } returns editor
        }
        val context: Context = mockk(relaxed = true) {
            every { getSharedPreferences("justchill_cloud_copy", Context.MODE_PRIVATE) } returns installed
        }
        val koin: Koin = koinApplication {
            androidContext(context)
            modules(androidPlatformModule)
        }.koin

        try {
            koin.get<Settings>(durableSettingsQualifier).putString("phone", "a1")

            verify(exactly = 1) { editor.commit() }
        } finally {
            koin.close()
        }
    }

    @Test
    fun `androidPlatformModule times a notice with the clock that runs while the phone sleeps`() {
        val koin: Koin = koinApplication { modules(androidPlatformModule) }.koin

        try {
            assertSame(DeviceTimeSource, koin.get<TimeSource>())
        } finally {
            koin.close()
        }
    }
}
