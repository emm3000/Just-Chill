package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

data class HomeUiState(
    val today: LocalDate,
    val month: YearMonth = YearMonth.of(today),
    val lastRead: HomePage? = null,
    val failure: ReadFailure? = null,
    val isMonthSheetOpen: Boolean = false,
    val isCopyHosted: Boolean = false,
) : UiState {

    val page: HomePage?
        get() = lastRead?.takeIf { read: HomePage -> read.month == month }

    val isLedgerEmpty: Boolean
        get() = lastRead is HomePage.EmptyLedger

    val currentMonth: YearMonth
        get() = YearMonth.of(today)

    val isMonthClosed: Boolean
        get() = month < currentMonth

    val placeKey: String
        get() = month.startInclusiveDay()

    val canPickMonth: Boolean
        get() = lastRead is HomePage.Answered

    val pickableMonths: List<YearMonth>
        get() {
            val firstMonth: YearMonth = (lastRead as? HomePage.Answered)?.firstMonth ?: return emptyList()
            return generateSequence(minOf(firstMonth, month), YearMonth::next)
                .takeWhile { pickable: YearMonth -> pickable <= currentMonth }
                .toList()
        }
}

internal fun HomeUiState.beingReadOn(today: LocalDate, month: YearMonth): HomeUiState {
    val retried: HomeUiState = copy(failure = failure?.copy(isRetrying = true))
    return if (page != null) retried else retried.copy(today = today, month = month)
}
