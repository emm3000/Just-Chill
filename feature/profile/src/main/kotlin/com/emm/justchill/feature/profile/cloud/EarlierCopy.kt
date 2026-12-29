package com.emm.justchill.feature.profile.cloud

sealed interface EarlierCopy {

    data object NoRecord : EarlierCopy

    data object Unread : EarlierCopy

    data object TakenByAnotherPhone : EarlierCopy

    data class NotConfirmed(val moment: CopyMoment, val isStale: Boolean) : EarlierCopy

    data class Kept(val moment: CopyMoment, val isStale: Boolean) : EarlierCopy
}
