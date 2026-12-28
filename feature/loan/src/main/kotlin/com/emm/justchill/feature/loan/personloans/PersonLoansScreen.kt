package com.emm.justchill.feature.loan.personloans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

@Composable
fun PersonLoansScreen(
    state: PersonLoansUiState,
    onIntent: (PersonLoansIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = state.personName, exit = HeaderExit.Back(onBack))
        when (val page: PersonLoansPageUi = state.page) {
            PersonLoansPageUi.Loading -> LoadingState(modifier = Modifier.weight(1f))

            is PersonLoansPageUi.Unreadable -> FailedState(
                title = "No pudimos leer estas deudas",
                isRetrying = page.isRetrying,
                onRetry = { onIntent(PersonLoansIntent.RetryClicked) },
                modifier = Modifier.weight(1f),
            )

            PersonLoansPageUi.Empty -> EmptyState(
                title = state.direction.nothingOwedWords(),
                text = NOTHING_NOTED,
                modifier = Modifier.weight(1f),
            )

            is PersonLoansPageUi.Loans -> PersonLoansList(
                page = page,
                direction = state.direction,
                canAskForMoney = state.paymentRequest != null,
                onIntent = onIntent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val previewLoan: Loan = Loan(
    id = LoanId("1"),
    personName = "Ana Torres",
    personKey = "ana torres",
    principal = Money(18_000L),
    interestBps = 0,
    totalDue = Money(18_000L),
    note = "Entradas al concierto",
    lentAt = LocalDateTime(2026, Month.NOVEMBER, 22, 12, 0),
)

@Preview
@PreviewRedmi15C
@Composable
private fun PersonLoansScreenPreview() {
    EmmTheme {
        PersonLoansScreen(
            state = PersonLoansUiState(
                personName = "Ana Torres",
                direction = LoanDirection.Lent,
                today = LocalDate(2026, Month.DECEMBER, 28),
                loans = listOf(LoanWithPayments(LoanBalance(previewLoan, Money.Zero), payments = emptyList())),
            ),
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun PersonLoansScreenEmptyPreview() {
    EmmTheme {
        PersonLoansScreen(
            state = PersonLoansUiState(
                personName = "Ana Torres",
                direction = LoanDirection.Borrowed,
                today = LocalDate(2026, Month.DECEMBER, 28),
                loans = emptyList(),
            ),
            onIntent = {},
            onBack = {},
        )
    }
}
