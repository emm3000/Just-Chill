package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.russhwolf.settings.MapSettings
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DefaultBackupMetadataStoreTest {

    private lateinit var settings: MapSettings
    private lateinit var store: DefaultBackupMetadataStore

    @Before
    fun setUp() {
        settings = MapSettings()
        store = DefaultBackupMetadataStore(settings)
    }

    @Test
    fun `a mark of a restored snapshot keeps its two moments apart`() {
        val mark = BackupMark(snapshotTakenAt = 100L, recordedAt = 200L, holdsWholeLedger = false)

        store.setMark("user-a", mark)

        assertEquals(mark, store.mark("user-a"))
    }

    @Test
    fun `never backed up returns null`() {
        assertNull(store.mark("user-a"))
    }

    @Test
    fun `a mark round-trips`() {
        val userId = "user-a"

        store.setMark(userId, BackupMark.uploadedAt(1_755_000_000_000L))

        assertEquals(BackupMark.uploadedAt(1_755_000_000_000L), store.mark(userId))
    }

    @Test
    fun `each user's watermark is isolated from every other user's`() {
        store.setMark("user-a", BackupMark.uploadedAt(1_755_000_000_000L))
        store.setMark("user-b", BackupMark.uploadedAt(1_800_000_000_000L))

        assertEquals(BackupMark.uploadedAt(1_755_000_000_000L), store.mark("user-a"))
        assertEquals(BackupMark.uploadedAt(1_800_000_000_000L), store.mark("user-b"))
    }

    @Test
    fun `clear removes only the cleared user's watermark`() {
        store.setMark("user-a", BackupMark.uploadedAt(1_755_000_000_000L))
        store.setMark("user-b", BackupMark.uploadedAt(1_800_000_000_000L))

        store.clear("user-a")

        assertNull(store.mark("user-a"))
        assertEquals(BackupMark.uploadedAt(1_800_000_000_000L), store.mark("user-b"))
    }

    @Test
    fun `clear leaves keys this store does not own alone`() {
        settings.putLong("last_synced_at_user-a", 300L)
        store.setMark("user-a", BackupMark.uploadedAt(100L))

        store.clear("user-a")

        assertEquals(300L, settings.getLong("last_synced_at_user-a", -1L))
    }

    @Test
    fun `a user who has never failed has no streak and no reason`() {
        assertEquals(BackupFailureState.None, store.failureState("user-a"))
    }

    @Test
    fun `recordFailure increments the streak and keeps the newest reason`() {
        assertEquals(
            BackupFailureState(1, BackupFailureReason.Network),
            store.recordFailure("user-a", BackupFailureReason.Network),
        )
        assertEquals(
            BackupFailureState(2, BackupFailureReason.Unverified),
            store.recordFailure("user-a", BackupFailureReason.Unverified),
        )

        assertEquals(BackupFailureState(2, BackupFailureReason.Unverified), store.failureState("user-a"))
    }

    @Test
    fun `the reason is persisted under its own name`() {
        store.recordFailure("user-a", BackupFailureReason.LocalDatabase)

        assertEquals("1|LocalDatabase", settings.getStringOrNull(settings.keys.single()))
    }

    @Test
    fun `clearFailures resets the streak and drops the reason with it`() {
        store.recordFailure("user-a", BackupFailureReason.Serialization)
        store.recordFailure("user-a", BackupFailureReason.Serialization)

        store.clearFailures("user-a")

        assertEquals(BackupFailureState.None, store.failureState("user-a"))
    }

    @Test
    fun `clearing the failures of every account keeps their marks and their consents`() {
        store.setMark("user-a", BackupMark.uploadedAt(100L))
        store.setDestinationDisclosed("user-b", 200L)
        store.recordFailure("user-a", BackupFailureReason.Network)
        store.recordFailure("user-b", BackupFailureReason.Unverified)

        store.clearFailuresOfEveryAccount()

        assertEquals(BackupFailureState.None, store.failureState("user-a"))
        assertEquals(BackupFailureState.None, store.failureState("user-b"))
        assertEquals(BackupMark.uploadedAt(100L), store.mark("user-a"))
        assertEquals(200L, store.destinationDisclosedAt("user-b"))
    }

    @Test
    fun `both halves of the streak are stored under a single key`() {
        store.recordFailure("user-a", BackupFailureReason.Network)

        assertEquals(1, settings.keys.size, "The streak must be one key, not a pair: ${settings.keys}")
    }

    @Test
    fun `an unparseable stored value reads as no failure at all`() {
        store.recordFailure("user-a", BackupFailureReason.Network)
        val key = settings.keys.single()

        settings.putString(key, "not-a-streak")
        assertEquals(BackupFailureState.None, store.failureState("user-a"))

        settings.putString(key, "abc|Network")
        assertEquals(BackupFailureState.None, store.failureState("user-a"))

        settings.putString(key, "99999999999999|Network")
        assertEquals(BackupFailureState.None, store.failureState("user-a"))
    }

    @Test
    fun `a reason this build has no name for keeps the count it came with`() {
        store.recordFailure("user-a", BackupFailureReason.Network)

        settings.putString(settings.keys.single(), "5|HashMismatch")

        assertEquals(BackupFailureState(5, null), store.failureState("user-a"))
    }

    @Test
    fun `each user's streak is isolated from every other user's`() {
        store.recordFailure("user-a", BackupFailureReason.Network)
        store.recordFailure("user-a", BackupFailureReason.Network)
        store.recordFailure("user-b", BackupFailureReason.LocalDatabase)

        assertEquals(BackupFailureState(2, BackupFailureReason.Network), store.failureState("user-a"))
        assertEquals(BackupFailureState(1, BackupFailureReason.LocalDatabase), store.failureState("user-b"))

        store.clearFailures("user-a")
        assertEquals(BackupFailureState(1, BackupFailureReason.LocalDatabase), store.failureState("user-b"))
    }

    @Test
    fun `the streak survives a fresh store built over the same settings`() {
        DefaultBackupMetadataStore(settings).apply {
            setMark("user-a", BackupMark.uploadedAt(1_755_000_000_000L))
            recordFailure("user-a", BackupFailureReason.Unauthorized)
            recordFailure("user-a", BackupFailureReason.Network)
        }

        val afterRestart = DefaultBackupMetadataStore(settings)

        assertEquals(BackupFailureState(2, BackupFailureReason.Network), afterRestart.failureState("user-a"))
        assertEquals(BackupMark.uploadedAt(1_755_000_000_000L), afterRestart.mark("user-a"))
    }

    @Test
    fun `clear removes the streak as well as the watermark, and only for that user`() {
        store.setMark("user-a", BackupMark.uploadedAt(1_755_000_000_000L))
        store.recordFailure("user-a", BackupFailureReason.Serialization)
        store.recordFailure("user-b", BackupFailureReason.Network)

        store.clear("user-a")

        assertNull(store.mark("user-a"))
        assertEquals(BackupFailureState.None, store.failureState("user-a"))
        assertEquals(BackupFailureState(1, BackupFailureReason.Network), store.failureState("user-b"))
    }

    @Test
    fun `a destination nobody disclosed reads as null`() {
        assertNull(store.destinationDisclosedAt("user-a"))
    }

    @Test
    fun `setDestinationDisclosed round-trips the moment it was disclosed`() {
        store.setDestinationDisclosed("user-a", 1_755_000_000_000L)

        assertEquals(1_755_000_000_000L, store.destinationDisclosedAt("user-a"))
    }

    @Test
    fun `disclosing one account's destination leaves every other account undisclosed`() {
        store.setDestinationDisclosed("user-a", 1_755_000_000_000L)

        assertNull(store.destinationDisclosedAt("user-b"))
    }

    @Test
    fun `clear removes the disclosure along with the rest, and only for that user`() {
        store.setDestinationDisclosed("user-a", 1_755_000_000_000L)
        store.setDestinationDisclosed("user-b", 1_800_000_000_000L)

        store.clear("user-a")

        assertNull(store.destinationDisclosedAt("user-a"))
        assertEquals(1_800_000_000_000L, store.destinationDisclosedAt("user-b"))
    }

    @Test
    fun `the disclosure is its own key, so writing it cannot lose the watermark`() {
        store.setMark("user-a", BackupMark.uploadedAt(1_755_000_000_000L))

        store.setDestinationDisclosed("user-a", 1_800_000_000_000L)

        assertEquals(BackupMark.uploadedAt(1_755_000_000_000L), store.mark("user-a"))
        assertEquals(2, settings.keys.size, "Two independent facts, two keys: ${settings.keys}")
    }

    @Test
    fun `the three preference keys carry their exact prefixes`() {
        store.setMark("user-a", BackupMark.uploadedAt(1_755_000_000_000L))
        store.recordFailure("user-a", BackupFailureReason.Network)
        store.setDestinationDisclosed("user-a", 1_800_000_000_000L)

        assertEquals(
            setOf(
                "backup_mark_user-a",
                "backup_failure_user-a",
                "backup_destination_disclosed_at_user-a",
            ),
            settings.keys,
        )
    }

    @Test
    fun `keys built for one user never collide with another whose id extends it`() {
        store.setMark("user", BackupMark.uploadedAt(100L))
        store.setMark("user-a", BackupMark.uploadedAt(200L))
        store.recordFailure("user", BackupFailureReason.Network)
        store.recordFailure("user-a", BackupFailureReason.Unverified)
        store.recordFailure("user-a", BackupFailureReason.Unverified)

        assertEquals(BackupMark.uploadedAt(100L), store.mark("user"))
        assertEquals(BackupMark.uploadedAt(200L), store.mark("user-a"))
        assertEquals(BackupFailureState(1, BackupFailureReason.Network), store.failureState("user"))
        assertEquals(BackupFailureState(2, BackupFailureReason.Unverified), store.failureState("user-a"))
    }
}
