package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.file.FileSaveResult

internal fun FileSaveResult.toProfileMessage(): ProfileMessage? = when (this) {
    FileSaveResult.Saved -> ProfileMessage.ExportDone
    FileSaveResult.Cancelled -> null
    FileSaveResult.Failed -> ProfileMessage.ExportFailed
    FileSaveResult.Incomplete -> ProfileMessage.ExportIncomplete
}

internal fun FileSaveResult.toReplaceFailure(): ReplaceFailure? = when (this) {
    FileSaveResult.Saved,
    FileSaveResult.Cancelled,
    -> null

    FileSaveResult.Failed -> ReplaceFailure.SaveFailed

    FileSaveResult.Incomplete -> ReplaceFailure.SaveIncomplete
}
