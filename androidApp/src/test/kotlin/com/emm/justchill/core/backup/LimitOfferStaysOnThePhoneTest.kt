package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.shell.AppHostRule
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class LimitOfferStaysOnThePhoneTest {

    @get:Rule
    val host = AppHostRule()

    private val preferences: AppPreferences
        get() = host.get()

    @Test
    fun `a snapshot does not carry the answer to the offer`() {
        val beforeTheAnswer: String = export()

        preferences.declineLimitOffer()

        assertEquals(beforeTheAnswer, export())
    }

    @Test
    fun `a restore leaves the answer of the phone alone`() {
        val madeBeforeTheAnswer: String = export()
        preferences.declineLimitOffer()

        runBlocking { FileCopies(host.get<SnapshotStore>()).restore(madeBeforeTheAnswer) }

        assertTrue(AppPreferences(host.get()).isLimitOfferDeclined.value)
    }

    private fun export(): String = runBlocking {
        host.get<BackupRepository>().exportToJson(exportedAt = 0L, appVersion = "2.7.0")
    }
}
