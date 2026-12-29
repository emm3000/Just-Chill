package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.russhwolf.settings.Settings

class DefaultBackupMetadataStore(private val settings: Settings) : BackupMetadataStore {

    override fun mark(userId: String): BackupMark? {
        val stored: String = settings.getStringOrNull(userKey(KEY_BACKUP_MARK_PREFIX, userId)) ?: return null
        val [snapshotTakenAt: String, recordedAt: String, holdsWholeLedger: String] = stored.split(FIELD_SEPARATOR)
        return BackupMark(snapshotTakenAt.toLong(), recordedAt.toLong(), holdsWholeLedger.toBooleanStrict())
    }

    override fun setMark(userId: String, mark: BackupMark) {
        settings.putString(
            userKey(KEY_BACKUP_MARK_PREFIX, userId),
            listOf(mark.snapshotTakenAt, mark.recordedAt, mark.holdsWholeLedger).joinToString("$FIELD_SEPARATOR"),
        )
    }

    override fun clearMark(userId: String) {
        settings.remove(userKey(KEY_BACKUP_MARK_PREFIX, userId))
    }

    override fun failureState(userId: String): BackupFailureState {
        val stored: String = settings.getStringOrNull(userKey(KEY_BACKUP_FAILURE_PREFIX, userId)).orEmpty()
        val count: Int = stored.substringBefore(FIELD_SEPARATOR).toIntOrNull() ?: return BackupFailureState.None
        val reasonName: String = stored.substringAfter(FIELD_SEPARATOR, "")
        return BackupFailureState(count, BackupFailureReason.fromNameOrNull(reasonName))
    }

    override fun recordFailure(userId: String, reason: BackupFailureReason): BackupFailureState {
        val next = BackupFailureState(
            consecutiveFailures = failureState(userId).consecutiveFailures + 1,
            lastReason = reason,
        )
        writeFailure(userId, next)
        return next
    }

    override fun clearFailures(userId: String) = writeFailure(userId, BackupFailureState.None)

    override fun clearFailuresOfEveryAccount() {
        settings.keys.filter { key: String -> key.startsWith(KEY_BACKUP_FAILURE_PREFIX) }.forEach(settings::remove)
    }

    override fun destinationDisclosedAt(userId: String): Long? {
        val value: Long = settings.getLong(userKey(KEY_DESTINATION_DISCLOSED_AT_PREFIX, userId), NEVER)
        return if (value == NEVER) null else value
    }

    override fun setDestinationDisclosed(userId: String, epochMillis: Long) {
        settings.putLong(userKey(KEY_DESTINATION_DISCLOSED_AT_PREFIX, userId), epochMillis)
    }

    override fun clear(userId: String) {
        clearMark(userId)
        settings.remove(userKey(KEY_BACKUP_FAILURE_PREFIX, userId))
        settings.remove(userKey(KEY_DESTINATION_DISCLOSED_AT_PREFIX, userId))
    }

    private fun writeFailure(userId: String, state: BackupFailureState) {
        settings.putString(
            userKey(KEY_BACKUP_FAILURE_PREFIX, userId),
            "${state.consecutiveFailures}$FIELD_SEPARATOR${state.lastReason?.name.orEmpty()}",
        )
    }

    private companion object {
        const val NEVER: Long = -1L
        const val KEY_BACKUP_MARK_PREFIX: String = "backup_mark_"
        const val KEY_BACKUP_FAILURE_PREFIX: String = "backup_failure_"
        const val KEY_DESTINATION_DISCLOSED_AT_PREFIX: String = "backup_destination_disclosed_at_"
        const val FIELD_SEPARATOR: Char = '|'
    }
}

private fun userKey(prefix: String, userId: String) = "$prefix$userId"
