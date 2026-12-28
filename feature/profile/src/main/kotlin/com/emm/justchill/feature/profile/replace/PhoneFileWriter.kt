package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.time.TodayFlow
import kotlin.time.Clock

internal class PhoneFileWriter(
    private val backupRepository: BackupRepository,
    private val todayFlow: TodayFlow,
    private val clock: Clock,
    private val appVersion: String,
) {
    suspend fun write(): PhoneFile {
        val json: String = backupRepository.exportToJson(
            exportedAt = clock.now().toEpochMilliseconds(),
            appVersion = appVersion,
        )
        return PhoneFile(name = "justchill-backup-${todayFlow.today()}.json", json = json)
    }
}
