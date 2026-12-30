package com.emm.justchill.core.preferences

import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.phonePreferences
import com.emm.justchill.core.testing.EMPTY_LEDGER
import com.emm.justchill.core.testing.FakeSnapshotStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class FirstLaunchSeenOnRestoreTest {

    private val phone: LocalSnapshot = EMPTY_LEDGER
    private val preferences = AppPreferences(phonePreferences())
    private val ledger = FakeSnapshotStore(phone)

    @Test
    fun `a copy that nobody waits for any more is still marked when it lands`() = runTest {
        val landing: CompletableDeferred<Unit> = CompletableDeferred()
        val held: SnapshotStore = object : SnapshotStore by ledger {
            override suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): ImportStats? {
                landing.await()
                return ledger.restore(snapshot, replacing)
            }
        }
        val bringing: Job = launch { FirstLaunchSeenOnRestore(held, preferences).restore(phone, replacing = phone) }
        runCurrent()
        assertFalse(preferences.firstLaunchSeen)

        bringing.cancel()
        landing.complete(Unit)
        bringing.join()

        assertTrue(preferences.firstLaunchSeen)
    }

    @Test
    fun `a copy refused because the phone changed marks nothing`() = runTest {
        val before: LocalSnapshot = phone.copy(loanDirections = emptySet())

        assertNull(FirstLaunchSeenOnRestore(ledger, preferences).restore(phone, replacing = before))

        assertFalse(preferences.firstLaunchSeen)
    }
}
