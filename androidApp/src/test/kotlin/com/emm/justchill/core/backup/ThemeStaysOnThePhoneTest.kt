package com.emm.justchill.core.backup

import android.content.SharedPreferences
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.preferences.ThemePreference
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.shell.AppHostRule
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ThemeStaysOnThePhoneTest {

    @get:Rule
    val host = AppHostRule()

    private val theme: ThemePreference
        get() = host.get()

    @Test
    fun `a snapshot is the same whatever the theme is`() {
        val snapshots: List<String> = ThemeChoice.entries.map { choice: ThemeChoice ->
            theme.choose(choice)
            export()
        }

        assertEquals(1, snapshots.distinct().size)
    }

    @Test
    fun `a restore leaves the theme of the phone alone`() {
        theme.choose(ThemeChoice.Dark)
        val madeInDark: String = export()
        theme.choose(ThemeChoice.Light)

        runBlocking { FileCopies(host.get<SnapshotStore>()).restore(madeInDark) }

        assertEquals(ThemeChoice.Light, theme.choice.value)
        assertEquals(ThemeChoice.Light, ThemePreference(host.get<SharedPreferences>()).choice.value)
    }

    private fun export(): String = runBlocking {
        host.get<BackupRepository>().exportToJson(exportedAt = 0L, appVersion = "2.7.0")
    }
}
