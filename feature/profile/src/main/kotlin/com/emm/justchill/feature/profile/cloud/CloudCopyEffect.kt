package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface CloudCopyEffect : UiEffect {

    data object OfferCopies : CloudCopyEffect
}
