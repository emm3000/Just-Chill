package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.BackupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeBackupRepository(latestLocalChangeAt: Long? = null) : BackupRepository {

    val latestChange: MutableStateFlow<Long?> = MutableStateFlow(latestLocalChangeAt)
    var canReadChanges: Boolean = true
    var canObserveChanges: Boolean = true

    override suspend fun exportToJson(exportedAt: Long, appVersion: String): String = "{}"

    override suspend fun latestLocalChangeAt(): Long? {
        check(canReadChanges) { "the disk does not answer" }
        return latestChange.value
    }

    override fun observeLatestLocalChangeAt(): Flow<Long?> = latestChange.map { change: Long? ->
        check(canObserveChanges) { "the disk does not answer" }
        change
    }
}
