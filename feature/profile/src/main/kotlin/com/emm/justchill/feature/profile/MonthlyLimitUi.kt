package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.Money

sealed interface MonthlyLimitUi {

    data object Reading : MonthlyLimitUi

    data object Unreadable : MonthlyLimitUi

    data class Answered(val amount: Money?) : MonthlyLimitUi
}

internal fun MonthlyLimitUi.afterFailure(): MonthlyLimitUi = when (this) {
    is MonthlyLimitUi.Answered -> this
    MonthlyLimitUi.Reading, MonthlyLimitUi.Unreadable -> MonthlyLimitUi.Unreadable
}
