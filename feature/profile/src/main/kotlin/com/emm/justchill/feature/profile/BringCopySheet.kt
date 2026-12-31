package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.CopySource
import com.emm.justchill.feature.profile.replace.ReplaceQuestion

sealed interface BringCopySheet {

    data object None : BringCopySheet

    data class Replace(val question: ReplaceQuestion) : BringCopySheet

    data class FileRefused(val reason: RefusedFile, val source: CopySource) : BringCopySheet
}
