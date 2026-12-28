package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.SectionTitle

@Composable
internal fun MonthSection(
    state: ProfileUiState,
    onLimitClick: () -> Unit,
    onCategoriesClick: () -> Unit,
    onAccountsClick: () -> Unit,
) {
    Column {
        SectionTitle(title = "Tu mes")
        SettingsRow(
            icon = Icons.Rounded.Speed,
            title = "Límite del mes",
            secondLine = state.limitLine,
            action = LabeledAction(label = "Cambiar el límite del mes", onClick = onLimitClick),
        )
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
    }
}
