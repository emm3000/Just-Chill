package com.emm.justchill.feature.transaction.split

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

internal val lunchSplit: SplitSpendUiState = SplitSpendUiState(
    today = LocalDate(2026, Month.DECEMBER, 27),
    spend = Transaction(
        transactionId = TransactionId("lunch"),
        type = TransactionType.Spend,
        amount = Money(8_000L),
        description = "Almuerzo",
        occurredAt = LocalDateTime(2026, Month.DECEMBER, 26, 13, 45),
        accountId = AccountId("yape"),
        categoryId = null,
    ),
)

@Preview
@PreviewRedmi15C
@Composable
private fun SplitSpendEmptyPreview() {
    EmmTheme { SplitSpendScreen(state = lunchSplit, onIntent = {}, onBack = {}) }
}

@Preview
@PreviewRedmi15C
@Composable
private fun SplitSpendEqualPreview() {
    EmmTheme {
        SplitSpendScreen(
            state = lunchSplit.copy(people = listOf(SplitPerson("Ana"), SplitPerson("Beto"), SplitPerson("Caro"))),
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun SplitSpendAboveTheAmountPreview() {
    EmmTheme {
        SplitSpendScreen(
            state = lunchSplit.copy(people = listOf(SplitPerson("Ana", customShare = Money(9_000L)))),
            onIntent = {},
            onBack = {},
        )
    }
}
