package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.hasOneNamed
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.presentation.account.suggestionsMissingFrom
import com.emm.justchill.core.presentation.mvi.UiState

data class AccountsUiState(
    val page: AccountsPage = AccountsPage.Loading,
    val editor: AccountEditorUi? = null,
    val suggestionAdd: SuggestionAddUi = SuggestionAddUi(),
) : UiState {

    private val rows: List<AccountRowUi> get() = (page as? AccountsPage.Loaded)?.accounts.orEmpty()

    val justAdded: List<AccountRowUi>
        get() = rows.filter { row: AccountRowUi -> suggestionAdd.tapped.any(row::isNamedAs) }

    val listed: List<AccountRowUi> get() = rows - justAdded.toSet()

    val suggestions: List<AccountSuggestion>
        get() = suggestionsMissingFrom(listed.map(AccountRowUi::account))

    val suggestionsAdded: Set<AccountSuggestion>
        get() = suggestionAdd.unread + suggestionAdd.tapped.filter { suggestion: AccountSuggestion ->
            justAdded.any { row: AccountRowUi -> row.isNamedAs(suggestion) }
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

    fun afterReading(rows: List<AccountRowUi>): AccountsUiState =
        copy(page = AccountsPage.Loaded(rows), suggestionAdd = suggestionAdd.read())

    fun opening(editor: AccountEditorUi): AccountsUiState =
        copy(editor = editor, suggestionAdd = suggestionAdd.copy(hasFailed = false))
}

private fun AccountRowUi.isNamedAs(suggestion: AccountSuggestion): Boolean =
    listOf(account).hasOneNamed(suggestion.name)
