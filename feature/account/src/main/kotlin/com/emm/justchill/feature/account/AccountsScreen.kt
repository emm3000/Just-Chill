package com.emm.justchill.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.atoms.EmmDialog
import com.emm.justchill.core.ui.atoms.IconBtnTone
import com.emm.justchill.core.ui.components.EmmButton
import com.emm.justchill.core.ui.components.EmmButtonVariant
import com.emm.justchill.core.ui.components.EmmTextInput
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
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
    val colors = LocalEmmColors.current
    val spacing = LocalEmmSpacing.current
    val listState: LazyListState = rememberLazyListState()

    TabReselectedEffect(AccountsRoute, reselections) { listState.animateScrollToItem(0) }

    Column(modifier = modifier.background(colors.bg)) {
        AccountsHeader(state = state, addAccount = addAccount)

        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = spacing.s3)) {
            if (state.accounts.isEmpty()) {
                item { EmptyState(onCreate = addAccount) }
            } else {
                items(state.accounts, key = { it.account.accountId.value }) { row ->
                    AccountRow(
                        row = row,
                        onEdit = { onIntent(AccountsIntent.OnEditClick(row.account)) },
                        onDelete = { onIntent(AccountsIntent.OnDeleteClick(row.account)) },
                    )
                }
            }

            item {
                LoansSection(
                    totalOwed = state.loansTotalOwed,
                    totalOwedIsPositive = state.loansTotalOwedIsPositive,
                    people = state.loansPeople,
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

@Composable
private fun EditAccountDialog(
    name: String,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    EmmDialog(
        title = "Editar cuenta",
        confirmLabel = "Guardar",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
    ) {
        EmmTextInput(
            value = name,
            onValueChange = onNameChange,
            label = "NOMBRE",
            placeholder = "ejm. Gasto diario",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DeleteAccountDialog(accountName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    EmmDialog(
        title = "¿Borrar «$accountName»?",
        confirmLabel = "Borrar",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        confirmTone = IconBtnTone.Danger,
    ) {
        Text(
            text = "Si tiene movimientos asociados, no se puede borrar.",
            style = type.bodyM,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun EmptyState(onCreate: () -> Unit) {
    val colors = LocalEmmColors.current
    val spacing = LocalEmmSpacing.current
    val type = LocalEmmType.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.s6, vertical = spacing.s8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.AccountBalanceWallet,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(spacing.s8),
        )
        Spacer(Modifier.height(spacing.s3))
        Text(text = "Aún sin cuentas", style = type.titleL, color = colors.textPrimary)
        Spacer(Modifier.height(spacing.s1))
        Text(
            text = "Crea una para empezar a registrar movimientos",
            style = type.bodyM,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(spacing.s5))
        EmmButton(text = "Crear cuenta", onClick = onCreate, variant = EmmButtonVariant.Secondary)
    }
}

private val previewMonth = YearMonth(2026, Month.AUGUST)

private val previewAccounts = listOf(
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
                accounts = previewAccounts,
                monthSpent = "S/ 193.45",
                monthIncome = "S/ 3,500.00",
                loansTotalOwed = "+S/ 500.00",
                loansTotalOwedIsPositive = true,
                loansPeople = listOf("Carlos"),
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
            state = AccountsUiState(month = previewMonth, accounts = previewAccounts),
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
            state = AccountsUiState(month = previewMonth),
            onIntent = {},
            addAccount = {},
            navigateToLoans = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
