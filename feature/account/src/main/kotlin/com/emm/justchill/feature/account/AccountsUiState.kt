package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.hasOneNamed
import com.emm.justchill.core.presentation.mvi.UiState

data class AccountsUiState(
    val page: AccountsPage = AccountsPage.Loading,
    val editor: AccountEditorUi? = null,
    val suggestionAdd: SuggestionAddUi = SuggestionAddUi(),
) : UiState {

    private val rows: List<AccountRowUi> get() = (page as? AccountsPage.Loaded)?.accounts.orEmpty()

    val suggestions: List<AccountSuggestion>
        get() {
            val accounts: List<Account> = rows.map(AccountRowUi::account)
            return accountSuggestions.filterNot { suggestion: AccountSuggestion ->
                accounts.hasOneNamed(suggestion.name)
            }
        }

    val deletion: AccountDeletion?
        get() {
            val opened: AccountRowUi =
                rows.find { row: AccountRowUi -> row.account.accountId == editor?.stored?.accountId } ?: return null
            return when {
                rows.size == 1 -> AccountDeletion.RefusedToTheLast
                opened.movementCount > 0 -> AccountDeletion.RefusedByMovements(opened.movementCount)
                else -> AccountDeletion.Allowed
            }
        }

    fun opening(editor: AccountEditorUi): AccountsUiState =
        copy(editor = editor, suggestionAdd = suggestionAdd.copy(failure = null))
}
