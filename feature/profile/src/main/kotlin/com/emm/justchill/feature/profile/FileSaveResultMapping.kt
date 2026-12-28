package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.file.FileSaveResult

internal fun FileSaveResult.toProfileMessage(): ProfileMessage? = when (this) {
    FileSaveResult.Saved -> ProfileMessage.ExportDone
    FileSaveResult.Cancelled -> null
    FileSaveResult.Failed -> ProfileMessage.ExportFailed
    FileSaveResult.Incomplete -> ProfileMessage.ExportIncomplete
}
