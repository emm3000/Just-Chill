package com.emm.justchill.feature.profile

import android.app.PendingIntent
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.mvi.UiEffect
import com.emm.justchill.feature.profile.replace.LandedCopy

sealed interface BringCopyEffect : UiEffect {
    data object PickFile : BringCopyEffect
    data class OpenGoogle(val screen: PendingIntent) : BringCopyEffect
    data class TellGoogleFailed(val failure: DomainException) : BringCopyEffect
    data class PhoneFileReady(val fileName: String, val json: String) : BringCopyEffect
    data class CopyLanded(val copy: LandedCopy) : BringCopyEffect
    data class Notify(val message: ProfileMessage) : BringCopyEffect
}
