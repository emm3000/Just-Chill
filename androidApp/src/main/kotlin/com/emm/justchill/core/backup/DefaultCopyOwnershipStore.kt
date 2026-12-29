package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import com.russhwolf.settings.Settings

class DefaultCopyOwnershipStore(private val settings: Settings) : CopyOwnershipStore {

    override fun copiesSettledUntil(userId: String): Long? =
        settings.getLongOrNull("$KEY_COPIES_SETTLED_UNTIL_PREFIX$userId")

    override fun settleCopiesUntil(userId: String, epochMillis: Long) {
        val settledUntil: Long = maxOf(epochMillis, copiesSettledUntil(userId) ?: epochMillis)
        settings.putLong("$KEY_COPIES_SETTLED_UNTIL_PREFIX$userId", settledUntil)
        putUnsettledUploads(userId, unsettledUploads(userId).filter { takenAt: Long -> takenAt > settledUntil })
    }

    override fun unsettledUploads(userId: String): Set<Long> =
        settings.getStringOrNull("$KEY_UNSETTLED_UPLOADS_PREFIX$userId")
            ?.split(UPLOAD_SEPARATOR)
            .orEmpty()
            .map(String::toLong)
            .toSet()

    override fun rememberUnsettledUpload(userId: String, epochMillis: Long) {
        val uploads: List<Long> = (unsettledUploads(userId) + epochMillis).toList()
        putUnsettledUploads(userId, uploads)
        if (uploads.size > MOST_UNSETTLED_UPLOADS) settleCopiesUntil(userId, uploads.first())
    }

    override fun isAnotherPhoneWriting(userId: String): Boolean =
        settings.getBoolean("$KEY_ANOTHER_PHONE_WRITING_PREFIX$userId", false)

    override fun setAnotherPhoneWriting(userId: String, isWriting: Boolean) {
        settings.putBoolean("$KEY_ANOTHER_PHONE_WRITING_PREFIX$userId", isWriting)
    }

    override fun clear(userId: String) {
        settings.remove("$KEY_COPIES_SETTLED_UNTIL_PREFIX$userId")
        settings.remove("$KEY_UNSETTLED_UPLOADS_PREFIX$userId")
        settings.remove("$KEY_ANOTHER_PHONE_WRITING_PREFIX$userId")
    }

    private fun putUnsettledUploads(userId: String, uploads: List<Long>) {
        val key: String = "$KEY_UNSETTLED_UPLOADS_PREFIX$userId"
        if (uploads.isEmpty()) settings.remove(key) else settings.putString(key, uploads.joinToString(UPLOAD_SEPARATOR))
    }

    private companion object {
        const val KEY_COPIES_SETTLED_UNTIL_PREFIX: String = "backup_copies_settled_until_"
        const val KEY_UNSETTLED_UPLOADS_PREFIX: String = "backup_unsettled_uploads_"
        const val KEY_ANOTHER_PHONE_WRITING_PREFIX: String = "backup_another_phone_writing_"
        const val MOST_UNSETTLED_UPLOADS: Int = 1_000
        const val UPLOAD_SEPARATOR: String = "|"
    }
}
