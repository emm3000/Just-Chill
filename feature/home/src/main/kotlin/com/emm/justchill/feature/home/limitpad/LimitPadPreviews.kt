package com.emm.justchill.feature.home.limitpad

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.ReadFailure
import kotlinx.datetime.Month

private val previewFirstLimit: LimitPadUiState = LimitPadUiState(
    read = LimitRead.Answered(
        month = YearMonth(2026, Month.DECEMBER),
        limit = null,
        spentMonthBefore = Money.Zero,
    ),
    typed = TypedAmount("1800"),
)

private val previewChange: LimitPadUiState = previewFirstLimit.copy(
    read = LimitRead.Answered(
        month = YearMonth(2026, Month.DECEMBER),
        limit = Money(180_000L),
        spentMonthBefore = Money(159_000L),
    ),
)

@Preview
@Composable
private fun LimitPadFirstDarkPreview() {
    LimitPadPreview(isDark = true, state = previewFirstLimit)
}

@Preview
@Composable
private fun LimitPadChangeLightPreview() {
    LimitPadPreview(isDark = false, state = previewChange)
}

@Preview
@Composable
private fun LimitPadRefusedPreview() {
    LimitPadPreview(
        isDark = true,
        state = previewFirstLimit.copy(typed = TypedAmount(), attempt = LimitAttempt.Refused, attemptCount = 1),
    )
}

@Preview
@Composable
private fun LimitPadUnreadablePreview() {
    LimitPadPreview(isDark = true, state = LimitPadUiState(read = LimitRead.Unreadable(ReadFailure())))
}

@Composable
private fun LimitPadPreview(isDark: Boolean, state: LimitPadUiState) {
    EmmTheme(isDark = isDark) {
        LimitPadScreen(state = state, onIntent = {}, onBack = {})
    }
}
