package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.presentation.file.FileSaveResult

internal fun FileSaveResult.toReplaceFailure(): ReplaceFailure? = when (this) {
    FileSaveResult.Saved,
    FileSaveResult.Cancelled,
    -> null

    FileSaveResult.Failed -> ReplaceFailure.SaveFailed

    FileSaveResult.Incomplete -> ReplaceFailure.SaveIncomplete
}
