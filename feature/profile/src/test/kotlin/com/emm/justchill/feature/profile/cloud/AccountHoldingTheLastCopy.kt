package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.domain.shared.backup.cloud.VerifiedCloudSnapshot
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

internal class AccountHoldingTheLastCopy(private val controller: BackupController) : CloudSnapshots {

    override suspend fun newestFirst(): List<CloudSnapshot> {
        val mark: BackupMark = controller.health.value.mark ?: return emptyList()
        val takenAt: Instant = Instant.fromEpochMilliseconds(mark.snapshotTakenAt)
        return listOf(cloudSnapshotTakenAt(takenAt.toLocalDateTime(TimeZone.UTC)))
    }

    override suspend fun verify(snapshot: CloudSnapshot): VerifiedCloudSnapshot = error("the status downloads nothing")
}
