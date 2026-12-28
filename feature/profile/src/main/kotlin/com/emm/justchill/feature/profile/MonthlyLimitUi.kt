package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.Money

sealed interface MonthlyLimitUi {

    data object Reading : MonthlyLimitUi

    data object Unreadable : MonthlyLimitUi

    data class Answered(val amount: Money?) : MonthlyLimitUi
}

internal fun MonthlyLimitUi.afterFailure(): MonthlyLimitUi =
    if (this is MonthlyLimitUi.Answered) this else MonthlyLimitUi.Unreadable
