package com.emm.justchill.feature.profile.drive

import android.app.PendingIntent
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface DriveCopyEffect : UiEffect {
    data class OpenGoogle(val screen: PendingIntent) : DriveCopyEffect
    data class TellGoogleFailed(val failure: DomainException) : DriveCopyEffect
    data object TellTurnedOff : DriveCopyEffect
    data object TellNoCopies : DriveCopyEffect
    data object TellCopiesDeleted : DriveCopyEffect
}
