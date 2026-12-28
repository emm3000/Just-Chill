package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.presentation.mvi.UiEffect
import com.emm.justchill.feature.profile.replace.LandedCopy

sealed interface ChooseCopyEffect : UiEffect {

    data class PhoneFileReady(val fileName: String, val json: String) : ChooseCopyEffect

    data class CopyLanded(val copy: LandedCopy) : ChooseCopyEffect

    data object Leave : ChooseCopyEffect
}
