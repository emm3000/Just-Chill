package com.emm.justchill.core.backup

import android.content.Context
import android.content.SharedPreferences
import com.emm.justchill.core.DefaultUniqueIdProvider
import com.emm.justchill.core.androidPlatformModule
import com.emm.justchill.core.di.clockAndIdModule
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.phoneDriveCopyPreferences
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class SavedDriveCopyMemoryTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val readAt: Instant = Instant.parse("2026-12-30T15:00:00.123Z")

    @Test
    fun `a new phone has copies off, no copy and no failure`() {
        val memory: DriveCopyMemory = openedAgain()

        assertFalse(memory.isOn)
        assertNull(memory.ledgerReadAt)
        assertNull(memory.lastFailure)
    }

    @Test
    fun `the code of the phone is made once`() {
        val code: String = openedAgain().phoneCode

        assertEquals(code, openedAgain().phoneCode)
    }

    @Test
    fun `everything is remembered when the app is opened again`() {
        val memory: DriveCopyMemory = openedAgain()

        memory.turnOn()
        memory.recordCopy(readAt)
        memory.recordFailure(DriveCopyFailure.DriveFull)

        assertTrue(openedAgain().isOn)
        assertEquals(readAt, openedAgain().ledgerReadAt)
        assertEquals(DriveCopyFailure.DriveFull, openedAgain().lastFailure)
    }

    @Test
    fun `a copy that went up forgets the failure`() {
        val memory: DriveCopyMemory = openedAgain()
        memory.recordFailure(DriveCopyFailure.DriveFull)

        memory.recordCopy(readAt)

        assertNull(memory.lastFailure)
    }

    @Test
    fun `turning copies on forgets the failure`() {
        val memory: DriveCopyMemory = openedAgain()
        memory.recordFailure(DriveCopyFailure.AccessLost)

        memory.turnOn()

        assertNull(openedAgain().lastFailure)
    }

    @Test
    fun `turning copies off keeps the code of the phone and the hour of its last copy`() {
        val memory: DriveCopyMemory = openedAgain()
        val code: String = memory.phoneCode
        memory.turnOn()
        memory.recordCopy(readAt)

        memory.turnOff()

        assertFalse(openedAgain().isOn)
        assertEquals(code, openedAgain().phoneCode)
        assertEquals(readAt, openedAgain().ledgerReadAt)
    }

    @Test
    fun `a last copy that is forgotten leaves copies on`() {
        val memory: DriveCopyMemory = openedAgain()
        memory.turnOn()
        memory.recordCopy(readAt)

        memory.forgetLastCopy()

        assertNull(openedAgain().ledgerReadAt)
        assertTrue(openedAgain().isOn)
    }

    @Test
    fun `nothing is left to write after the call returns`() {
        val preferences = PreferencesThatNeverWriteLater(phoneDriveCopyPreferences())
        val memory: DriveCopyMemory = SavedDriveCopyMemory(preferences, DefaultUniqueIdProvider)

        val code: String = memory.phoneCode
        memory.turnOn()
        memory.recordCopy(readAt)
        memory.recordFailure(DriveCopyFailure.NoNetwork)
        memory.forgetLastCopy()
        memory.turnOff()

        assertEquals(code, openedAgain().phoneCode)
    }

    @Test
    fun `it lives in the file that Android does not copy`() {
        val graph: Koin = koinApplication {
            androidContext(context)
            modules(androidPlatformModule, clockAndIdModule)
        }.koin

        graph.get<DriveCopyMemory>().turnOn()
        graph.close()

        assertTrue(File(context.dataDir, "shared_prefs/justchill_cloud_copy.xml").exists())
    }

    private fun openedAgain(): DriveCopyMemory =
        SavedDriveCopyMemory(phoneDriveCopyPreferences(), DefaultUniqueIdProvider)
}

private class PreferencesThatNeverWriteLater(private val phone: SharedPreferences) : SharedPreferences by phone {

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor by phone.edit() {
        override fun apply(): Unit = error("a kill now would lose this")
    }
}
