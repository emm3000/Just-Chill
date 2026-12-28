package com.emm.justchill.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

private val previewDay: LocalDate = LocalDate(2026, Month.DECEMBER, 27)

private val previewAnswer: MonthAnswer = MonthAnswer(
    today = previewDay,
    spend = Money(115_560L),
    income = Money(320_000L),
    net = Money(204_440L),
    runningSpend = List(27) { day: Int -> Money((day + 1) * 4_280L) },
    reference = LineReference.MonthBefore(
        month = YearMonth(2026, Month.NOVEMBER),
        runningSpend = List(30) { day: Int -> Money((day + 1) * 5_000L) },
        difference = Money(-19_440L),
    ),
)

@Preview
@Composable
private fun HomeDarkPreview() {
    HomePreview(isDark = true, state = HomeUiState(openedOn = previewDay, answer = previewAnswer))
}

@Preview
@Composable
private fun HomeLightPreview() {
    HomePreview(isDark = false, state = HomeUiState(openedOn = previewDay, answer = previewAnswer))
}

@Preview
@Composable
private fun HomeFailedPreview() {
    HomePreview(isDark = true, state = HomeUiState(openedOn = previewDay, failure = ReadFailure()))
}

@Composable
private fun HomePreview(isDark: Boolean, state: HomeUiState) {
    EmmTheme(isDark = isDark) { HomeScreen(state = state, onIntent = {}, onOpenSettings = {}) }
}
