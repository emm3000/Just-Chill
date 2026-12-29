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
import com.emm.justchill.feature.transaction.accountoptions.AccountOptions
import com.emm.justchill.feature.transaction.accountoptions.accountQuestion
import com.emm.justchill.feature.transaction.edit.EditTransactionPage
import com.emm.justchill.feature.transaction.edit.populatedEditorPage

@Composable
internal fun EditAccountSheet(
    page: EditTransactionPage.Editing,
    onPick: (Account) -> Unit,
    onAddNewAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    EmmSheet(onDismissRequest = onDismiss) {
        SheetTitle(text = page.type.accountQuestion)
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            AccountOptions(
                accounts = page.accounts,
                selected = page.account,
                onPick = onPick,
            )
        }
        QuietButton(
            label = "Agregar otra cuenta",
            onClick = {
                onDismiss()
                onAddNewAccount()
            },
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
        EditAccountSheet(page = populatedEditorPage(), onPick = {}, onAddNewAccount = {}, onDismiss = {})
    }
}
