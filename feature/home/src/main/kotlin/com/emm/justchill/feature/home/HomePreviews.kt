package com.emm.justchill.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.limit.LeftToSpend
import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.atTime

private val previewDay: LocalDate = LocalDate(2026, Month.DECEMBER, 27)

private val previewAnswer: MonthAnswer = MonthAnswer(
    today = previewDay,
    month = YearMonth.of(previewDay),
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

private val previewPage: HomePage.Answered = HomePage.Answered(
    answer = previewAnswer,
    firstMonth = YearMonth(2026, Month.AUGUST),
    isLimitOffered = false,
    days = listOf(
        MonthDayUi(
            date = previewDay,
            title = "Hoy",
            spend = Money(1_800L),
            transactions = listOf(
                DayTransactionUi(
                    transactionId = TransactionId("lunch"),
                    type = TransactionType.Spend,
                    amount = Money(1_800L),
                    title = "Almuerzo",
                    detail = "Comida · Yape",
                    icon = CategoryIcon.Food,
                    colorId = "orange",
                ),
            ),
        ),
    ),
)

@Preview
@Composable
private fun HomeDarkPreview() {
    HomePreview(isDark = true, state = HomeUiState(today = previewDay, lastRead = previewPage))
}

@Preview
@Composable
private fun HomeLightPreview() {
    HomePreview(isDark = false, state = HomeUiState(today = previewDay, lastRead = previewPage))
}

@Preview
@Composable
private fun HomeWithLimitPreview() {
    HomePreview(isDark = true, state = previewStateWithLimit(limit = Money(180_000L)))
}

@Preview
@Composable
private fun HomeOverLimitPreview() {
    HomePreview(isDark = false, state = previewStateWithLimit(limit = Money(100_000L)))
}

@Preview
@Composable
private fun HomeUnreadableLimitPreview() {
    HomePreview(
        isDark = true,
        state = previewStateWith(LineReference.UnreadableLimit(isRetrying = false, isFirstDayOfLedger = false)),
    )
}

@Preview
@Composable
private fun HomeLimitOfferPreview() {
    HomePreview(isDark = true, state = HomeUiState(previewDay, lastRead = previewPage.copy(isLimitOffered = true)))
}

@Preview
@Composable
private fun HomeMonthSheetPreview() {
    HomePreview(
        isDark = true,
        state = HomeUiState(today = previewDay, lastRead = previewPage, isMonthSheetOpen = true),
    )
}

@Preview
@Composable
private fun HomeEmptyLedgerPreview() {
    HomePreview(isDark = true, state = HomeUiState(today = previewDay, lastRead = HomePage.EmptyLedger(previewDay)))
}

@Preview
@Composable
private fun HomeFailedPreview() {
    HomePreview(isDark = true, state = HomeUiState(today = previewDay, failure = ReadFailure()))
}

private fun previewStateWithLimit(limit: Money): HomeUiState {
    val spent: Transaction = Transaction.Empty.copy(
        type = TransactionType.Spend,
        amount = previewAnswer.spend,
        occurredAt = previewDay.atTime(hour = 12, minute = 0),
    )
    val leftToSpend = LeftToSpend(limit, MonthByDay(previewAnswer.month, listOf(spent)))
    return previewStateWith(
        LineReference.Limit(leftToSpend, perDay = leftToSpend.perDay(previewDay), isFirstDayOfLedger = false),
    )
}

private fun previewStateWith(reference: LineReference): HomeUiState = HomeUiState(
    today = previewDay,
    lastRead = previewPage.copy(answer = previewAnswer.copy(reference = reference)),
)

@Composable
private fun HomePreview(isDark: Boolean, state: HomeUiState) {
    EmmTheme(isDark = isDark) {
        HomeScreen(
            state = state,
            onIntent = {},
            onOpenSearch = {},
            onOpenSettings = {},
            onOpenTransaction = {},
            onOpenLimitPad = {},
            isBringingCopy = false,
            onBringCopy = {},
        )
    }
}
