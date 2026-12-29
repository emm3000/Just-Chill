package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.ExportHistory
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.feature.profile.replace.PhoneFile
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class PhoneFileExport(
    private val phoneFileWriter: PhoneFileWriter,
    private val exportHistory: ExportHistory,
    private val todayFlow: TodayFlow,
) {

    suspend fun write(): PhoneFile = phoneFileWriter.write()

    fun recordSaved(): Unit = exportHistory.recordExport()

    fun lastOne(): LastExportUi = lastOneAsOf(todayFlow.today())

    fun lastOneAsDaysPass(): Flow<LastExportUi> = todayFlow().map(::lastOneAsOf)

    private fun lastOneAsOf(today: LocalDate): LastExportUi =
        exportHistory.daysSinceLastExport(today)?.let(LastExportUi::DaysAgo) ?: LastExportUi.Never
}
