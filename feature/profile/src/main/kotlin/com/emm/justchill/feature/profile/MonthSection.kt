package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.People
import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.SectionTitle

@Composable
internal fun MonthSection(
    state: ProfileUiState,
    onCategoriesClick: () -> Unit,
    onAccountsClick: () -> Unit,
    onLoansClick: () -> Unit,
) {
    Column {
        SectionTitle(title = "Tu mes")
        SettingsRow(
            icon = Icons.Rounded.Category,
            title = "Categorías",
            secondLine = state.categoriesLine,
            action = LabeledAction(label = "Ver tus categorías", onClick = onCategoriesClick),
        )
        SettingsRow(
            icon = Icons.Rounded.AccountBalanceWallet,
            title = "Con qué pagas",
            secondLine = state.accountsLine,
            action = LabeledAction(label = "Ver con qué pagas", onClick = onAccountsClick),
        )
        SettingsRow(
            icon = Icons.Rounded.People,
            title = "Deudas",
            secondLine = "Lo que te deben",
            action = LabeledAction(label = "Ver las deudas", onClick = onLoansClick),
        )
    }
}
