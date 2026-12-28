package com.emm.justchill.feature.profile.cloud

sealed interface EarlierCopy {

    data object NoRecord : EarlierCopy

    data object Unread : EarlierCopy

    data class Kept(val moment: CopyMoment, val isStale: Boolean) : EarlierCopy
}
