package com.emm.justchill.feature.loan.loans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.dropUnlessResumed
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.BottomBarSpace
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.preview.PreviewRedmi15C
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.loan.LoansRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

private const val ADD_LOAN_LABEL: String = "Anotar una deuda"

@Composable
fun LoansScreen(
    state: LoansUiState,
    onIntent: (LoansIntent) -> Unit,
    modifier: Modifier = Modifier,
    reselections: Flow<BottomBarRoute> = emptyFlow(),
) {
    val listState: LazyListState = rememberLazyListState()
    val aboveTheBar: Modifier = Modifier.padding(bottom = BottomBarSpace)
    val page: LoansPageUi = state.page
    val onRetry: () -> Unit = { onIntent(LoansIntent.RetryClicked) }
    val onAddLoan: () -> Unit = dropUnlessResumed { onIntent(LoansIntent.AddLoanClicked) }

    TabReselectedEffect(LoansRoute, reselections) { listState.animateScrollToItem(0) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        LoansHeader(hasAddChip = page != LoansPageUi.Empty, onAddLoan = onAddLoan)
        when (page) {
            LoansPageUi.Loading -> LoadingState(modifier = aboveTheBar.weight(1f))

            is LoansPageUi.Unreadable -> FailedState(
                title = "No pudimos leer tus deudas",
                isRetrying = page.isRetrying,
                onRetry = onRetry,
                modifier = aboveTheBar.weight(1f),
            )

            LoansPageUi.Empty -> EmptyState(
                title = "Cuentas claras",
                text = "Nadie te debe y no debes nada. Si prestas o te prestan, anótalo aquí. " +
                    "Si pagaste por todos, abre ese gasto y repártelo.",
                action = { NeutralButton(label = ADD_LOAN_LABEL, onClick = onAddLoan) },
                modifier = aboveTheBar.weight(1f),
            )

            is LoansPageUi.People -> PeopleList(
                page = page,
                listState = listState,
                onRetry = onRetry,
                onOpenPerson = { person ->
                    onIntent(LoansIntent.PersonClicked(person.personKey, person.personName, person.direction))
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LoansHeader(hasAddChip: Boolean, onAddLoan: () -> Unit) {
    ScreenHeader(
        title = "Deudas",
        actionsArtwork = LocalEmmSpacing.current.s12,
        actions = if (hasAddChip) {
            { AddLoanChip(onAddLoan) }
        } else {
            null
        },
    )
}

@Composable
private fun AddLoanChip(onClick: () -> Unit) {
    EmmChip(
        label = "Deuda",
        spokenLabel = ADD_LOAN_LABEL,
        onClick = onClick,
        leading = {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(LocalEmmSpacing.current.s5),
            )
        },
    )
}

@Preview
@PreviewRedmi15C
@Composable
private fun LoansScreenPreview() {
    EmmTheme {
        LoansScreen(
            state = LoansUiState(
                today = LocalDate(2026, Month.DECEMBER, 28),
                balances = listOf(
                    DirectedPersonBalance(
                        personKey = "ana torres",
                        personName = "Ana Torres",
                        direction = LoanDirection.Lent,
                        status = PersonBalanceStatus.Open(Money(24_500L), LocalDate(2026, Month.NOVEMBER, 22)),
                    ),
                    DirectedPersonBalance(
                        personKey = "rosa",
                        personName = "Rosa",
                        direction = LoanDirection.Borrowed,
                        status = PersonBalanceStatus.Open(Money(8_000L), LocalDate(2026, Month.DECEMBER, 3)),
                    ),
                    DirectedPersonBalance(
                        personKey = "juan",
                        personName = "Juan",
                        direction = LoanDirection.Lent,
                        status = PersonBalanceStatus.Settled(LocalDate(2026, Month.DECEMBER, 20)),
                    ),
                ),
            ),
            onIntent = {},
        )
    }
}

@Preview
@PreviewRedmi15C
@Composable
private fun LoansScreenEmptyPreview() {
    EmmTheme {
        LoansScreen(
            state = LoansUiState(today = LocalDate(2026, Month.DECEMBER, 28), balances = emptyList()),
            onIntent = {},
        )
    }
}
