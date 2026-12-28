package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupFailureState
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore

internal class FakeBackupMetadataStore : BackupMetadataStore {

    override fun mark(userId: String): BackupMark? = null

    override fun setMark(userId: String, mark: BackupMark): Unit = Unit

    override fun failureState(userId: String): BackupFailureState = BackupFailureState.None

    override fun recordFailure(userId: String, reason: BackupFailureReason): BackupFailureState =
        BackupFailureState.None

    override fun clearFailures(userId: String): Unit = Unit

    override fun destinationDisclosedAt(userId: String): Long? = null

    override fun setDestinationDisclosed(userId: String, epochMillis: Long): Unit = Unit

    override fun clear(userId: String): Unit = Unit
}
