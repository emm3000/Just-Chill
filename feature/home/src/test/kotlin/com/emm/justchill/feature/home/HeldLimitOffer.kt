package com.emm.justchill.feature.home

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class HeldLimitOffer : LimitOffer {

    private val declined: MutableStateFlow<Boolean> = MutableStateFlow(false)

    override val isLimitOfferDeclined: StateFlow<Boolean> = declined

    override fun declineLimitOffer() {
        declined.value = true
    }
}
