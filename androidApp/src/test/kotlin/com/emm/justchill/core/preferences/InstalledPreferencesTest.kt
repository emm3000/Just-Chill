package com.emm.justchill.core.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.emm.justchill.core.androidPlatformModule
import com.emm.justchill.core.appModules
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.presentation.theme.ThemeChoice
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class InstalledPreferencesTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    private val installed: SharedPreferences = context.getSharedPreferences("justchill_prefs", Context.MODE_PRIVATE)

    private val koin: Koin = koinApplication {
        androidContext(context)
        modules(appModules(androidPlatformModule) + module { factory<TimeZone> { TimeZone.UTC } })
    }.koin

    @Before
    fun writeWhatAnInstalledAppHolds() {
        installed.edit(commit = true) {
            putBoolean("first_launch_seen", true)
            putString("theme", "light")
            putBoolean("limit_offer_declined", true)
            putLong("last_local_export_at", Instant.parse("2026-08-25T15:00:00Z").toEpochMilliseconds())
        }
    }

    @After
    fun closeTheGraph() {
        koin.close()
    }

    @Test
    fun `an update does not show the welcome page again`() {
        assertTrue(koin.get<AppPreferences>().firstLaunchSeen)
    }

    @Test
    fun `an update keeps the theme`() {
        assertEquals(ThemeChoice.Light, koin.get<ThemePreference>().choice.value)
    }

    @Test
    fun `an update does not offer again the limit that was declined`() {
        assertTrue(koin.get<AppPreferences>().isLimitOfferDeclined.value)
    }

    @Test
    fun `an update still knows the day of the last export`() {
        assertEquals(3, koin.get<ExportHistory>().daysSinceLastExport(LocalDate(2026, 8, 28)))
    }

    @Test
    fun `what the app writes keeps the names and the types of the file`() {
        installed.edit(commit = true) { clear() }

        koin.get<AppPreferences>().firstLaunchSeen = true
        koin.get<AppPreferences>().declineLimitOffer()
        koin.get<ThemePreference>().choose(ThemeChoice.Phone)
        koin.get<ExportHistory>().recordExport()

        assertEquals(
            mapOf(
                "first_launch_seen" to Boolean::class,
                "limit_offer_declined" to Boolean::class,
                "theme" to String::class,
                "last_local_export_at" to Long::class,
            ),
            installed.all.mapValues { [_, value: Any?] -> checkNotNull(value)::class },
        )
    }
}
