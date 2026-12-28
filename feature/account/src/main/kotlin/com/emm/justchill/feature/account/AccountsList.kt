package com.emm.justchill.feature.account

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.account.AccountSuggestionChips
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.OutdatedRowsNotice
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun AccountsList(
    page: AccountsPage.Loaded,
    state: AccountsUiState,
    scrollState: ScrollState,
    onIntent: (AccountsIntent) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(bottom = spacing.s8)) {
        if (page.freshness != AccountsFreshness.UpToDate) {
            OutdatedRowsNotice(
                text = "No pudimos volver a leer con qué pagas.",
                isRetrying = page.freshness == AccountsFreshness.RetryingOutdated,
                onRetry = { onIntent(AccountsIntent.RetryClicked) },
                modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
            )
        }
        Text(
            text = "JustChill anota con qué pagaste. No ve tus saldos ni entra a tu banco.",
            style = LocalEmmType.current.bodyL,
            color = LocalEmmColors.current.textSecondary,
            modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
        )
        page.accounts.forEach { row: AccountRowUi ->
            AccountRow(row = row, onClick = { onIntent(AccountsIntent.AccountClicked(row.account)) })
        }
        SectionTitle(title = "Agregar con un toque")
        AccountSuggestionChips(
            suggestions = state.suggestions,
            failure = state.suggestionAdd.failure,
            failureCount = state.suggestionAdd.failureCount,
            onAdd = { suggestion -> onIntent(AccountsIntent.SuggestionClicked(suggestion)) },
            onOther = { onIntent(AccountsIntent.OtherClicked) },
            modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s1),
        )
    }
}

@Composable
private fun AccountRow(row: AccountRowUi, onClick: () -> Unit) {
    ListRow(
        title = row.account.name,
        secondLine = movementCountLine(row.movementCount),
        end = RowEnd.Chevron,
        lead = { IconPlate(icon = row.account.type.toIcon()) },
        action = LabeledAction(label = "Cambiar ${row.account.name}", onClick = onClick),
    )
}
