package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

data class HomeUiState(val openedOn: LocalDate, val answer: MonthAnswer? = null, val failure: ReadFailure? = null) :
    UiState {

    val month: YearMonth
        get() = answer?.month ?: YearMonth.of(openedOn)
}
