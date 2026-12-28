package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.ui.account.AccountSuggestionChips
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.SheetExit
import com.emm.justchill.feature.transaction.accountoptions.AccountOptions
import com.emm.justchill.feature.transaction.accountoptions.accountQuestion
import com.emm.justchill.feature.transaction.capture.AccountAddProgress
import com.emm.justchill.feature.transaction.capture.AddTransactionIntent
import com.emm.justchill.feature.transaction.capture.AddTransactionUiState
import com.emm.justchill.feature.transaction.capture.populatedCaptureState
import com.emm.justchill.feature.transaction.rememberSheetExit

private const val ADD_FAILED: String = "No se agregó. Prueba otra vez"

@Composable
internal fun AccountSheet(
    state: AddTransactionUiState,
    onIntent: (AddTransactionIntent) -> Unit,
    onAddNewAccount: () -> Boolean,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val exit: SheetExit = rememberSheetExit()
    val onDismiss: () -> Unit = { onIntent(AddTransactionIntent.OnSheetDismissed) }

    EmmSheet(onDismissRequest = onDismiss, sheetState = exit.sheetState) {
        SheetTitle(text = state.transactionType.accountQuestion)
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
                    exit.unlessLeaving {
                        onIntent(AddTransactionIntent.OnAccountSelected(account))
                        onDismiss()
                    }
                },
            )
            SectionTitle(title = "Agregar con un toque")
            AccountSuggestionChips(
                suggestions = state.accountSuggestions,
                failure = ADD_FAILED.takeIf { state.accountAdd.progress == AccountAddProgress.Failed },
                failureCount = state.accountAdd.failureCount,
                onAdd = { suggestion ->
                    exit.unlessLeaving { onIntent(AddTransactionIntent.OnAccountSuggested(suggestion)) }
                },
                onOther = { exit.leaveTo(onAddNewAccount) },
                modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s1),
            )
        }
    }
}

@PreviewAtom
@Composable
private fun AccountSheetPreview() {
    EmmTheme {
        AccountSheet(state = populatedCaptureState(), onIntent = {}, onAddNewAccount = { true })
    }
}
