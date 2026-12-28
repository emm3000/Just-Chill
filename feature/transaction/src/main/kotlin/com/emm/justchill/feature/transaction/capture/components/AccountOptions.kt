package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.capture.populatedCaptureState

@Composable
internal fun AccountOptions(accounts: List<Account>, selected: Account?, onPick: (Account) -> Unit) {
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
private fun AccountOptionsPreview() {
    EmmTheme {
        AccountOptions(
            accounts = populatedCaptureState().accounts,
            selected = populatedCaptureState().accountSelected,
            onPick = {},
        )
    }
}
