package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.feature.profile.replace.PhoneFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

class PhoneFileExport(
    private val backupRepository: BackupRepository,
    private val exportHistory: ExportHistory,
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

    fun recordSaved(): Unit = exportHistory.recordExport()

    fun lastOne(): LastExportUi = lastOneAsOf(todayFlow.today())

    fun lastOneAsDaysPass(): Flow<LastExportUi> = todayFlow().map(::lastOneAsOf)

    private fun lastOneAsOf(today: LocalDate): LastExportUi =
        exportHistory.daysSinceLastExport(today)?.let(LastExportUi::DaysAgo) ?: LastExportUi.Never
}
