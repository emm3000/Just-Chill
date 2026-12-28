package com.emm.justchill.core.domain.shared.backup

import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview

sealed interface RestoreOutcome {

    data class Restored(val stats: ImportStats) : RestoreOutcome

    data class PhoneChanged(val preview: RestorePreview) : RestoreOutcome
}
