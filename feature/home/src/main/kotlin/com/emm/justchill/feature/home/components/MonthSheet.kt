package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.monthYearLabel
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.sheets.MonthChips
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.feature.home.CALENDAR_HINT
import com.emm.justchill.feature.home.HomeIntent
import com.emm.justchill.feature.home.HomePage
import com.emm.justchill.feature.home.HomeUiState
import com.emm.justchill.feature.home.ReadFailure
import com.emm.justchill.feature.home.emptyMonthTitle
import kotlinx.datetime.LocalDate

@Composable
internal fun MonthSheet(state: HomeUiState, onIntent: (HomeIntent) -> Unit, onPickDay: (LocalDate) -> Unit) {
    val onRetry: () -> Unit = { onIntent(HomeIntent.RetryClicked) }

    EmmSheet(onDismissRequest = { onIntent(HomeIntent.MonthSheetDismissed) }) {
        SheetTitle(text = state.month.monthYearLabel())
        MonthChips(
            months = state.pickableMonths,
            chosen = state.month,
            currentMonth = state.currentMonth,
            onPick = { month: YearMonth -> onIntent(HomeIntent.MonthPicked(month)) },
        )
        SheetBody {
            when (val page: HomePage? = state.page) {
                is HomePage.Answered -> ReadMonth(page, state.failure, onRetry, onPickDay)
                is HomePage.EmptyLedger, null -> UnreadMonth(state, onRetry)
            }
        }
    }
}

@Composable
private fun ColumnScope.SheetBody(content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
}

@Composable
private fun ReadMonth(
    page: HomePage.Answered,
    failure: ReadFailure?,
    onRetry: () -> Unit,
    onPickDay: (LocalDate) -> Unit,
) {
    if (failure != null) OutdatedPageNotice(isRetrying = failure.isRetrying, onRetry = onRetry)
    MonthCalendar(
        month = page.month,
        today = page.today,
        days = page.days,
        foot = if (page.days.isEmpty()) page.answer.emptyMonthTitle() else CALENDAR_HINT,
        onPickDay = onPickDay,
    )
}

@Composable
private fun UnreadMonth(state: HomeUiState, onRetry: () -> Unit) {
    InPlaceOfTheCalendar(state = state) {
        val failure: ReadFailure? = state.failure
        if (failure == null) {
            LoadingState(modifier = Modifier.matchParentSize())
        } else {
            FailedState(
                title = "No pudimos leer este mes",
                isRetrying = failure.isRetrying,
                onRetry = onRetry,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun InPlaceOfTheCalendar(state: HomeUiState, content: @Composable BoxScope.() -> Unit) {
    Box {
        MonthCalendar(
            month = state.month,
            today = state.today,
            days = emptyList(),
            foot = CALENDAR_HINT,
            onPickDay = {},
            modifier = Modifier.alpha(0f).clearAndSetSemantics {},
        )
        content()
    }
}
