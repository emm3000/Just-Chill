package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.backup.ExportHistory
import kotlinx.datetime.LocalDate

internal class FakeExportHistory : ExportHistory {

    var exports: Int = 0
        private set

    override fun daysSinceLastExport(today: LocalDate): Int? = null

    override fun recordExport() {
        exports++
    }
}
