package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot

sealed interface AccountCopies {

    data object Loading : AccountCopies

    data object NeedsSession : AccountCopies

    data object None : AccountCopies

    data class NotRead(val reason: CopyRefusal) : AccountCopies

    data class Listed(val newestFirst: List<CloudSnapshot>) : AccountCopies
}
