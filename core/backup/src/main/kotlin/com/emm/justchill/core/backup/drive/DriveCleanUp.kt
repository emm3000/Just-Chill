package com.emm.justchill.core.backup.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyName
import com.emm.justchill.core.domain.shared.backup.RetentionCandidate
import com.emm.justchill.core.domain.shared.backup.SnapshotRetention
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

class DriveCleanUp(private val drive: DriveCopies, private val zone: TimeZone) {

    suspend fun deleteExpired(phoneCode: String, now: Instant) {
        val copies: List<DriveCopy> = drive.all()
        val ofThePhone: List<RetentionCandidate> = copies.mapNotNull { copy: DriveCopy -> copy.candidateOf(phoneCode) }
        val expired: List<String> = SnapshotRetention.expired(ofThePhone, now, zone)
        copies.filter { copy: DriveCopy -> copy.id in expired }.forEach { copy: DriveCopy -> drive.delete(copy) }
    }
}

private fun DriveCopy.candidateOf(phoneCode: String): RetentionCandidate? {
    val copyName: DriveCopyName? = DriveCopyName.parse(name)
    if (copyName?.phoneCode != phoneCode) return null
    return RetentionCandidate(id, copyName.takenAt.toEpochMilliseconds())
}
