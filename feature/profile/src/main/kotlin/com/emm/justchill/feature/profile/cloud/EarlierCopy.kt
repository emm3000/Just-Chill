package com.emm.justchill.feature.profile.cloud

sealed interface EarlierCopy {

    data object NoRecord : EarlierCopy

    data object Unread : EarlierCopy

    data class LastKnown(val moment: CopyMoment, val isStale: Boolean) : EarlierCopy
}
