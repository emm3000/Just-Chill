package com.emm.justchill.feature.home

import kotlinx.coroutines.flow.StateFlow

interface LimitOffer {

    val isLimitOfferDeclined: StateFlow<Boolean>

    fun declineLimitOffer()
}
