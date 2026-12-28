package com.emm.justchill.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.Month

@Composable
fun AccountsScreen(
    state: AccountsUiState,
    onIntent: (AccountsIntent) -> Unit,
    addAccount: () -> Unit,
    navigateToLoans: () -> Unit,
    modifier: Modifier = Modifier,
    reselections: Flow<BottomBarRoute> = emptyFlow(),
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val listState: LazyListState = rememberLazyListState()

    TabReselectedEffect(AccountsRoute, reselections) { listState.animateScrollToItem(0) }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = spacing.s6),
        modifier = modifier.background(LocalEmmColors.current.bg),
    ) {
        item { AccountsHeader(state = state, addAccount = addAccount) }

        when {
            state.isUnreadable -> item {
                UnreadAccountsCallout(
                    unread = if (state.loans.isUnreadable) "tus cuentas ni tus préstamos" else "tus cuentas",
                )
            }

            !state.isLoaded -> Unit

            state.accounts.isEmpty() -> item { AccountsEmptyState(onCreate = addAccount) }

            else -> {
                item { SectionHeader(title = "Por cuenta", modifier = Modifier.padding(top = spacing.s6)) }
                items(state.accounts, key = { it.id }) { row: AccountMonthUi ->
                    AccountRow(
                        row = row,
                        keptMonth = state.month.takeIf { state.hasReadFailed },
                        onEdit = { onIntent(AccountsIntent.OnEditClick(row.account)) },
                        onDelete = { onIntent(AccountsIntent.OnDeleteClick(row.account)) },
                    )
                }
            }
        }

        if (state.isLoaded || state.hasReadFailed) {
            item {
                LoansSection(
                    loans = state.loans,
                    shouldSayReadFailed = state.isLoaded && state.loans.isUnreadable,
                    onClick = navigateToLoans,
                )
            }
        }
    }

    if (state.pendingEdit != null) {
        EditAccountDialog(
            name = state.editName,
            onNameChange = { onIntent(AccountsIntent.OnEditNameChange(it)) },
            onConfirm = { onIntent(AccountsIntent.OnEditConfirm) },
            onDismiss = { onIntent(AccountsIntent.OnEditDismiss) },
        )
    }

    state.pendingDelete?.let { account ->
        DeleteAccountDialog(
            accountName = account.name,
            onConfirm = { onIntent(AccountsIntent.OnDeleteConfirm) },
            onDismiss = { onIntent(AccountsIntent.OnDeleteDismiss) },
        )
    }
}

private val previewMonth: YearMonth = YearMonth(2026, Month.AUGUST)

private val previewAccounts: List<AccountMonthUi> = listOf(
    AccountMonthUi(
        account = Account(accountId = AccountId("1"), name = "BCP", type = AccountType.Bank),
        movementCount = 5,
        net = "−S/ 193.45",
        netIsPositive = false,
    ),
    AccountMonthUi(
        account = Account(accountId = AccountId("2"), name = "Efectivo", type = AccountType.Cash),
        movementCount = 0,
        net = "S/ 0.00",
        netIsPositive = false,
    ),
    AccountMonthUi(
        account = Account(accountId = AccountId("3"), name = "Yape", type = AccountType.Wallet),
        movementCount = 12,
        net = "+S/ 1,240.00",
        netIsPositive = true,
    ),
)

@Preview
@Composable
private fun AccountsScreenPreview() {
    EmmTheme {
        AccountsScreen(
            state = AccountsUiState(
                month = previewMonth,
                isLoaded = true,
                accounts = previewAccounts,
                monthSpent = "S/ 193.45",
                monthIncome = "S/ 1,240.00",
                monthNet = "+S/ 1,046.55",
                monthNetIsPositive = true,
                loans = LoansTotalUi(
                    isLoaded = true,
                    totalOwed = "+S/ 500.00",
                    totalOwedIsPositive = true,
                    people = listOf("Carlos"),
                ),
            ),
            onIntent = {},
            addAccount = {},
            navigateToLoans = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview
@Composable
private fun AccountsScreenZeroTotalsPreview() {
    EmmTheme {
        AccountsScreen(
            state = AccountsUiState(
                month = previewMonth,
                isLoaded = true,
                accounts = previewAccounts,
                loans = LoansTotalUi(isLoaded = true),
            ),
            onIntent = {},
            addAccount = {},
            navigateToLoans = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview
@Composable
private fun AccountsScreenEmptyPreview() {
    EmmTheme {
        AccountsScreen(
            state = AccountsUiState(month = previewMonth, isLoaded = true, loans = LoansTotalUi(isLoaded = true)),
            onIntent = {},
            addAccount = {},
            navigateToLoans = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
