package com.emm.justchill.core

import android.content.Context
import android.content.SharedPreferences
import com.emm.justchill.core.di.backupModule
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.platform.DeviceTimeSource
import com.emm.justchill.core.session.KeystoreSessionManager
import com.emm.justchill.core.shortcuts.ComboShortcutRetirement
import com.russhwolf.settings.Settings
import io.github.jan.supabase.auth.SessionManager
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.TimeSource

class AndroidPlatformModuleTest {

    @Test
    fun `androidPlatformModule keeps the supabase session behind the Keystore`() {
        val koin = koinApplication {
            androidContext(mockk<Context>(relaxed = true))
            modules(androidPlatformModule)
        }.koin

        try {
            assertIs<KeystoreSessionManager>(
                koin.get<SessionManager>(),
                "androidPlatformModule no longer stores the Supabase session encrypted.",
            )
            assertSame(
                koin.get<KeystoreSessionManager>(),
                koin.get<SessionManager>(),
                "The launch sweep and the Supabase client no longer share one session manager.",
            )
        } finally {
            koin.close()
        }
    }

    @Test
    fun `the preferences this install already wrote are still the ones the app reads`() {
        val installed: SharedPreferences = mockk {
            every { getBoolean("_migrated_from_build_id", any()) } returns true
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
    fun `the last copy is forgotten on disk by the time the call returns`() {
        val editor: SharedPreferences.Editor = mockk {
            every { remove("backup_mark_ana") } returns this@mockk
            every { commit() } returns true
            every { apply() } just Runs
        }
        val installed: SharedPreferences = mockk {
            every { getBoolean("_migrated_from_build_id", any()) } returns true
            every { edit() } returns editor
        }
        val context: Context = mockk(relaxed = true) {
            every { getSharedPreferences("justchill_prefs", Context.MODE_PRIVATE) } returns installed
        }
        val koin: Koin = koinApplication {
            androidContext(context)
            modules(androidPlatformModule, backupModule)
        }.koin

        try {
            koin.get<BackupMetadataStore>().clearMark("ana")

            verify(exactly = 1) { editor.commit() }
        } finally {
            koin.close()
        }
    }

    @Test
    fun `the session is kept in the one file the extraction rules exclude`() {
        val context: Context = mockk(relaxed = true)
        val koin: Koin = koinApplication {
            androidContext(context)
            modules(androidPlatformModule)
        }.koin

        try {
            koin.get<SessionManager>()

            verify(exactly = 1) { context.getSharedPreferences(any(), any()) }
            verify(exactly = 1) { context.getSharedPreferences("justchill_auth", Context.MODE_PRIVATE) }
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

    @Test
    fun `androidPlatformModule binds the retirement of the combo shortcuts`() {
        val koin = koinApplication {
            androidContext(mockk<Context>(relaxed = true))
            modules(androidPlatformModule)
        }.koin

        try {
            koin.get<ComboShortcutRetirement>()
        } finally {
            koin.close()
        }
    }
}
