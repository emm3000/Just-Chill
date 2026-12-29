package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import com.emm.justchill.core.domain.shared.backup.cloud.hasCopyFromAnotherPhone
import com.emm.justchill.core.domain.shared.backup.cloud.isCopyTakenAt
import kotlin.time.Instant

internal class AnotherPhone(private val copyDecisions: CopyDecisionStore, private val published: PublishedHealth) {

    fun startUpload(userId: String, takenAt: Instant): UploadToAccount {
        val upload = UploadToAccount(userId, takenAt, settledBefore = copyDecisions.copiesSettledUntil(userId))
        copyDecisions.settleCopiesUntil(userId, takenAt.toEpochMilliseconds())
        return upload
    }

    fun lookIn(foundTakenAt: List<Instant>, upload: UploadToAccount) {
        val isForgotten: Boolean = copyDecisions.copiesSettledUntil(upload.userId) == null
        if (isForgotten) return
        val besideTheUpload: List<Instant> = foundTakenAt.filterNot { found: Instant ->
            found.isCopyTakenAt(upload.takenAt.toEpochMilliseconds())
        }
        copyDecisions.setAnotherPhoneWriting(
            userId = upload.userId,
            isWriting = besideTheUpload.hasCopyFromAnotherPhone(upload.settledBefore),
        )
        published.publish(upload.userId)
    }

    fun settleUntil(userId: String, epochMillis: Long) {
        copyDecisions.settleCopiesUntil(userId, epochMillis)
        copyDecisions.setAnotherPhoneWriting(userId, isWriting = false)
        published.publish(userId)
    }
}
