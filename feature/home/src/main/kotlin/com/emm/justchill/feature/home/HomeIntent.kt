package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface HomeIntent : UiIntent {
    data object ScreenShown : HomeIntent
    data object RetryClicked : HomeIntent
    data object MonthTitleClicked : HomeIntent
    data object MonthSheetDismissed : HomeIntent
    data object ClosedMonthLeft : HomeIntent
    data object CopyTold : HomeIntent
    data object LimitOfferDeclined : HomeIntent
    data class MovementSaved(val month: YearMonth) : HomeIntent
    data class MonthPicked(val month: YearMonth) : HomeIntent
    data class DayPicked(val day: LocalDate) : HomeIntent
}
