package com.emm.justchill.core.domain.shared.backup

interface BackupMetadataStore : BackupMarkReader {

    fun setMark(userId: String, mark: BackupMark)

    fun clearMark(userId: String)

    fun failureState(userId: String): BackupFailureState

    fun recordFailure(userId: String, reason: BackupFailureReason): BackupFailureState

    fun clearFailures(userId: String)

    fun clearFailuresOfEveryAccount()

    fun destinationDisclosedAt(userId: String): Long?

    fun setDestinationDisclosed(userId: String, epochMillis: Long)

    fun clear(userId: String)
}
