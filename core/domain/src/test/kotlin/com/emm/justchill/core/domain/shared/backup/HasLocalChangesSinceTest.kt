package com.emm.justchill.core.domain.shared.backup

import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HasLocalChangesSinceTest {

    private companion object {
        const val T: Long = 1_785_856_445_000L
    }

    @Test
    fun `an empty database is never dirty, even with no backup ever taken`() {
        assertFalse(hasLocalChangesSince(latestLocalChangeAt = null, mark = null))
        assertFalse(hasLocalChangesSince(latestLocalChangeAt = null, mark = BackupMark.uploadedAt(T)))
    }

    @Test
    fun `a device that has never backed up is dirty as soon as it holds anything`() {
        assertTrue(hasLocalChangesSince(latestLocalChangeAt = T, mark = null))
        assertTrue(hasLocalChangesSince(latestLocalChangeAt = 0L, mark = null))
    }

    @Test
    fun `a change after the last backup is dirty`() {
        assertTrue(hasLocalChangesSince(latestLocalChangeAt = T + 1, mark = BackupMark.uploadedAt(T)))
    }

    @Test
    fun `a change at the exact instant of the last backup is NOT dirty`() {
        assertFalse(hasLocalChangesSince(latestLocalChangeAt = T, mark = BackupMark.uploadedAt(T)))
    }

    @Test
    fun `a change before the last backup is not dirty`() {
        assertFalse(hasLocalChangesSince(latestLocalChangeAt = T - 1, mark = BackupMark.uploadedAt(T)))
    }

    @Test
    fun `a snapshot that left rows of the phone alone is dirty from the instant it came back`() {
        val mark = BackupMark(snapshotTakenAt = T - 1, recordedAt = T, holdsWholeLedger = false)

        assertTrue(hasLocalChangesSince(latestLocalChangeAt = T, mark = mark))
    }
}
