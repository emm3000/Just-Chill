package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.mvi.UiEffect
import com.emm.justchill.feature.profile.replace.LandedCopy

sealed interface BringCopyEffect : UiEffect {
    data object PickFile : BringCopyEffect
    data class PhoneFileReady(val fileName: String, val json: String) : BringCopyEffect
    data class CopyLanded(val copy: LandedCopy) : BringCopyEffect
    data class Notify(val message: ProfileMessage) : BringCopyEffect
}
