package com.emm.justchill.core.domain.shared.backup.cloud

import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview

sealed interface CloudRestoreOutcome {

    data class Restored(val stats: ImportStats) : CloudRestoreOutcome

    data class PhoneChanged(val preview: RestorePreview) : CloudRestoreOutcome
}
