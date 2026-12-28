package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.capture.components.AccountOptions
import com.emm.justchill.feature.transaction.capture.components.SheetExit
import com.emm.justchill.feature.transaction.capture.components.accountQuestion
import com.emm.justchill.feature.transaction.capture.components.rememberSheetExit
import com.emm.justchill.feature.transaction.edit.EditTransactionPage
import com.emm.justchill.feature.transaction.edit.populatedEditorPage

@Composable
internal fun EditAccountSheet(
    page: EditTransactionPage.Editing,
    onPick: (Account) -> Unit,
    onAddNewAccount: () -> Boolean,
    onDismiss: () -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val exit: SheetExit = rememberSheetExit()

    EmmSheet(onDismissRequest = onDismiss, sheetState = exit.sheetState) {
        SheetTitle(text = page.type.accountQuestion)
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            AccountOptions(
                accounts = page.accounts,
                selected = page.account,
                onPick = { account: Account -> exit.unlessLeaving { onPick(account) } },
            )
        }
        QuietButton(
            label = "Agregar otra cuenta",
            onClick = { exit.leaveTo(onAddNewAccount) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.s5)
                .padding(top = spacing.s2, bottom = spacing.s4),
        )
    }
}

@PreviewAtom
@Composable
private fun EditAccountSheetPreview() {
    EmmTheme {
        EditAccountSheet(page = populatedEditorPage(), onPick = {}, onAddNewAccount = { true }, onDismiss = {})
    }
}
