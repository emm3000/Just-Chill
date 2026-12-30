package com.emm.justchill.core.backup

import android.content.Context
import android.content.SharedPreferences
import com.emm.justchill.core.CLOUD_COPY_PREFS_NAME
import com.emm.justchill.core.PREFS_NAME
import com.emm.justchill.core.androidPlatformModule
import com.emm.justchill.core.di.backupModule
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals

private const val USER_ID: String = "ana"

@RunWith(RobolectricTestRunner::class)
class CloudCopyRecordStaysOnThePhoneTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val koin: Koin = koinApplication {
        androidContext(context)
        modules(androidPlatformModule, backupModule)
    }.koin
    private val metadata: BackupMetadataStore = koin.get()
    private val copyDecisions: CopyDecisionStore = koin.get()

    @Before
    fun writeTheWholeRecord() {
        metadata.setMark(USER_ID, BackupMark(snapshotTakenAt = 1L, recordedAt = 2L, holdsWholeLedger = true))
        metadata.recordFailure(USER_ID, BackupFailureReason.entries.first())
        metadata.setDestinationDisclosed(USER_ID, epochMillis = 3L)
        copyDecisions.keepThisPhone(USER_ID)
        copyDecisions.setAwaitingDecision(USER_ID, isAwaiting = true)
        copyDecisions.rememberNameWrittenHere(USER_ID, fileName = "one.json")
    }

    @After
    fun closeTheGraph() {
        koin.close()
    }

    @Test
    fun `the preferences that Android copies hold nothing about the copies in the account`() {
        assertEquals(emptyList(), keysOf(PREFS_NAME).filter { key: String -> key.startsWith("backup_") })
    }

    @Test
    fun `a forgotten account leaves nothing in the file that stays`() {
        metadata.clear(USER_ID)
        copyDecisions.clear(USER_ID)

        assertEquals(emptyList(), keysOf(CLOUD_COPY_PREFS_NAME))
    }

    private fun keysOf(fileName: String): List<String> {
        val preferences: SharedPreferences = context.getSharedPreferences(fileName, Context.MODE_PRIVATE)
        return preferences.all.keys.sorted()
    }
}
