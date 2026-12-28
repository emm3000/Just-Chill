package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.account.AccountSuggestionChips
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.atoms.rememberExpandedSheetState
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.capture.AccountAddProgress
import com.emm.justchill.feature.transaction.capture.AddTransactionIntent
import com.emm.justchill.feature.transaction.capture.AddTransactionUiState
import com.emm.justchill.feature.transaction.capture.populatedCaptureState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val ADD_FAILED: String = "No se agregó. Prueba otra vez"

@Composable
internal fun AccountSheet(
    state: AddTransactionUiState,
    onIntent: (AddTransactionIntent) -> Unit,
    onAddNewAccount: () -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val sheetState: SheetState = rememberExpandedSheetState()
    val scope: CoroutineScope = rememberCoroutineScope()
    val onDismiss: () -> Unit = { onIntent(AddTransactionIntent.OnSheetDismissed) }

    EmmSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        SheetTitle(text = state.transactionType.accountQuestion())
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = spacing.s4),
        ) {
            AccountOptions(
                accounts = state.accounts,
                selected = state.accountSelected,
                onPick = { account: Account ->
                    onIntent(AddTransactionIntent.OnAccountSelected(account))
                    onDismiss()
                },
            )
            SectionTitle(title = "Agregar con un toque")
            AccountSuggestionChips(
                suggestions = state.accountSuggestions,
                failure = ADD_FAILED.takeIf { state.accountAdd.progress == AccountAddProgress.Failed },
                failureCount = state.accountAdd.failureCount,
                onAdd = { suggestion -> onIntent(AddTransactionIntent.OnAccountSuggested(suggestion)) },
                onOther = {
                    scope.launch {
                        sheetState.hide()
                        onAddNewAccount()
                    }
                },
                modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s1),
            )
        }
    }
}

private fun TransactionType.accountQuestion(): String = when (this) {
    TransactionType.Spend -> "¿Con qué pagaste?"
    TransactionType.Income -> "¿Con qué te pagaron?"
}

@Composable
private fun AccountOptions(accounts: List<Account>, selected: Account?, onPick: (Account) -> Unit) {
    Column(modifier = Modifier.selectableGroup()) {
        accounts.forEach { account: Account ->
            ListRow(
                title = account.name,
                end = RowEnd.Check(isSelected = account.accountId == selected?.accountId),
                lead = { IconPlate(icon = account.type.icon) },
                action = LabeledAction(label = "Elegir") { onPick(account) },
            )
        }
    }
}

@PreviewAtom
@Composable
private fun AccountSheetPreview() {
    EmmTheme {
        AccountSheet(state = populatedCaptureState(), onIntent = {}, onAddNewAccount = {})
    }
}
