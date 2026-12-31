package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.StoppedCopies
import com.emm.justchill.core.presentation.month.pickableMonths
import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

data class HomeUiState(
    val today: LocalDate,
    val month: YearMonth = YearMonth.of(today),
    val lastRead: HomePage.Read? = null,
    val hasFailedRead: Boolean = false,
    val isMonthSheetOpen: Boolean = false,
    val stoppedCopies: StoppedCopies? = null,
) : UiState {

    val page: HomePage
        get() = when {
            lastRead?.month == month -> lastRead
            hasFailedRead -> HomePage.Unreadable
            else -> HomePage.Loading
        }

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
            return pickableMonths(firstMonth = firstMonth, shownMonth = month, currentMonth = currentMonth)
        }
}
