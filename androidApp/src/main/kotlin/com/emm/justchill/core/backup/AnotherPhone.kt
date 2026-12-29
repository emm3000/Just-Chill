package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import com.emm.justchill.core.domain.shared.backup.cloud.hasCopyFromAnotherPhone
import kotlin.time.Instant

internal class AnotherPhone(
    private val copyOwnership: CopyOwnershipStore,
    private val published: PublishedHealth,
    private val recordLock: BackupRecordLock,
) {

    fun rememberUpload(userId: String, takenAt: Instant): Unit = synchronized(recordLock) {
        copyOwnership.rememberUnsettledUpload(userId, takenAt.toEpochMilliseconds())
    }

    fun lookIn(foundTakenAt: List<Instant>, userId: String, uploadedAt: Instant): Unit = synchronized(recordLock) {
        val unsettledUploads: Set<Long> = copyOwnership.unsettledUploads(userId)
        val isForgotten: Boolean = uploadedAt.toEpochMilliseconds() !in unsettledUploads
        if (isForgotten) return
        val isWriting: Boolean =
            foundTakenAt.hasCopyFromAnotherPhone(copyOwnership.copiesSettledUntil(userId), unsettledUploads)
        settle(userId, uploadedAt, isWriting)
    }

    fun settleUntil(userId: String, moment: Instant): Unit = synchronized(recordLock) {
        settle(userId, moment, isWriting = false)
    }

    private fun settle(userId: String, moment: Instant, isWriting: Boolean) {
        copyOwnership.settleCopiesUntil(userId, moment.toEpochMilliseconds())
        copyOwnership.setAnotherPhoneWriting(userId, isWriting)
        published.publish(userId)
    }
}
