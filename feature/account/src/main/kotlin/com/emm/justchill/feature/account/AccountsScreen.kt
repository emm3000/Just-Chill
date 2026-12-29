package com.emm.justchill.feature.account

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.ui.account.AccountSuggestionChips
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.navigation.ignoreDoubleTapAcrossPages
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun AccountsScreen(
    state: AccountsUiState,
    onIntent: (AccountsIntent) -> Unit,
    exit: HeaderExit,
    modifier: Modifier = Modifier,
) {
    val scrollState: ScrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg)
            .ignoreDoubleTapAcrossPages { state.page to state.suggestionAdd.hasFailed },
    ) {
        ScreenHeader(title = "Con qué pagas", exit = exit)
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (val page: AccountsPage = state.page) {
                AccountsPage.Loading -> LoadingState()

                is AccountsPage.Failed -> FailedState(
                    title = "No pudimos leer con qué pagas",
                    isRetrying = page.isRetrying,
                    onRetry = { onIntent(AccountsIntent.RetryClicked) },
                )

                is AccountsPage.Loaded -> if (state.listed.isEmpty()) {
                    NoAccounts(state = state, onIntent = onIntent)
                } else {
                    AccountsList(page = page, state = state, scrollState = scrollState, onIntent = onIntent)
                }
            }
        }
    }

    state.editor?.let { editor: AccountEditorUi ->
        AccountEditorSheet(editor = editor, deletion = state.deletion, onIntent = onIntent)
    }
}

@Composable
private fun NoAccounts(state: AccountsUiState, onIntent: (AccountsIntent) -> Unit) {
    val firstSentence: String = if (state.suggestionsAdded.isEmpty()) {
        "Agrega al menos una para poder anotar."
    } else {
        "Listo, ya puedes anotar con qué pagaste."
    }

    EmptyState(
        title = "¿Con qué pagas?",
        text = "$firstSentence JustChill no ve tus saldos ni entra a tu banco.",
        action = {
            AccountSuggestionChips(
                suggestions = state.suggestions,
                added = state.suggestionsAdded,
                hasFailed = state.suggestionAdd.hasFailed,
                failureCount = state.suggestionAdd.failureCount,
                onAdd = { suggestion -> onIntent(AccountsIntent.SuggestionClicked(suggestion)) },
                onOther = { onIntent(AccountsIntent.OtherClicked) },
            )
        },
    )
}

private val previewState: AccountsUiState = AccountsUiState(
    page = AccountsPage.Loaded(
        listOf(
            AccountRowUi(Account(AccountId("yape"), "Yape", AccountType.Wallet), movementCount = 214),
            AccountRowUi(Account(AccountId("cash"), "Efectivo", AccountType.Cash), movementCount = 141),
            AccountRowUi(Account(AccountId("bcp"), "BCP", AccountType.Bank), movementCount = 0),
        ),
    ),
)

@PreviewAtom
@Composable
private fun AccountsScreenPreview() {
    EmmTheme { AccountsScreen(state = previewState, onIntent = {}, exit = HeaderExit.Back {}) }
}

@PreviewAtom
@Composable
private fun AccountsScreenEmptyPreview() {
    EmmTheme {
        AccountsScreen(
            state = AccountsUiState(page = AccountsPage.Loaded(emptyList())),
            onIntent = {},
            exit = HeaderExit.Back {},
        )
    }
}
