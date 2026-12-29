package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountMovementCountsRepository
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.account.CreateAccountUseCase
import com.emm.justchill.core.domain.account.DeleteAccountUseCase
import com.emm.justchill.core.domain.account.UpdateAccountUseCase
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach

class AccountsViewModel(
    private val accountRepository: AccountRepository,
    private val movementCountsRepository: AccountMovementCountsRepository,
    private val createAccount: CreateAccountUseCase,
    private val updateAccount: UpdateAccountUseCase,
    private val deleteAccount: DeleteAccountUseCase,
) : MviViewModel<AccountsUiState, AccountsIntent, AccountsEffect>(AccountsUiState()) {

    private val accountsRead: RestartableRead = RestartableRead(::readAccounts)

    override fun onIntent(intent: AccountsIntent) {
        when (intent) {
            AccountsIntent.ScreenShown -> {
                updateSuggestionAdd { settled() }
                readAgainIfStopped()
            }

            AccountsIntent.RetryClicked -> readAgainIfStopped()

            is AccountsIntent.SuggestionClicked -> addSuggested(intent.suggestion)

            AccountsIntent.OtherClicked -> updateState { opening(AccountEditorUi()) }

            is AccountsIntent.AccountClicked -> updateState { opening(AccountEditorUi(intent.account)) }

            is AccountsIntent.NameChanged -> updateEditor { withTypedName(intent.value) }

            is AccountsIntent.OfTheEditor -> onEditorIntent(intent)
        }
    }

    private fun onEditorIntent(intent: AccountsIntent.OfTheEditor) {
        val editor: AccountEditorUi = currentState.editor ?: return
        if (editor.isBusy) return
        when (intent) {
            is AccountsIntent.NameRefused -> updateEditor { afterRefusing(intent.value) }
            is AccountsIntent.TypeSelected -> updateEditor { copy(type = intent.type) }
            is AccountsIntent.SaveClicked -> save(editor.withTypedName(intent.name))
            AccountsIntent.DeleteClicked -> editor.stored?.let(::delete)
            AccountsIntent.EditorDismissed -> updateState { copy(editor = null) }
        }
    }

    private fun readAccounts(): Job = combine(
        accountRepository.all(),
        movementCountsRepository.movementCounts(),
    ) { accounts: List<Account>, counts: Map<AccountId, Int> ->
        accounts.map { account: Account -> AccountRowUi(account, movementCount = counts[account.accountId] ?: 0) }
    }
        .onEach { rows: List<AccountRowUi> -> updateState { afterReading(rows) } }
        .launchSafeIn(
            onError = {
                updateState { copy(page = page.afterAFailedRead()) }
                null
            },
        )

    private fun readAgainIfStopped() {
        if (currentState.page == AccountsPage.Unreadable) updateState { copy(page = AccountsPage.Loading) }
        accountsRead.restartIfStopped()
    }

    private fun addSuggested(suggestion: AccountSuggestion) {
        if (suggestion in currentState.suggestionAdd.adding) return
        updateSuggestionAdd { started(suggestion) }
        launchSafe(
            onError = { error: DomainException ->
                updateSuggestionAdd { failed(suggestion, error) }
                null
            },
        ) {
            val added: AccountId = createAccount(name = suggestion.name, type = suggestion.type)
            updateSuggestionAdd { ended(suggestion) }
            if (currentState.suggestionAdd.isAllAdded) sendEffect(AccountsEffect.AccountAdded(added))
        }
    }

    private fun save(editor: AccountEditorUi) {
        if (!editor.hasSomethingToSave) return
        updateState { copy(editor = editor) }
        if (!editor.hasNameThatFits) return updateEditor { withProblem(AccountEditorProblem.NameTooLong) }
        val stored: Account? = editor.stored
        if (stored == null) {
            writeThenClose(AccountEditorTask.Saving) {
                sendEffect(AccountsEffect.AccountAdded(createAccount(name = editor.name, type = editor.type)))
            }
        } else {
            writeThenClose(AccountEditorTask.Saving) {
                updateAccount(stored.accountId, AccountUpsert(stored.accountId, editor.name, editor.type))
            }
        }
    }

    private fun delete(stored: Account) {
        writeThenClose(AccountEditorTask.Deleting) { deleteAccount(stored.accountId) }
    }

    private fun writeThenClose(task: AccountEditorTask, write: suspend () -> Unit) {
        updateEditor { copy(task = task, problem = null) }
        updateSuggestionAdd { settled() }
        launchSafe(
            onError = { error: DomainException ->
                updateEditor { withProblem(error.toEditorProblem()) }
                null
            },
        ) {
            write()
            updateState { copy(editor = null) }
        }
    }

    private fun updateEditor(reducer: AccountEditorUi.() -> AccountEditorUi) {
        updateState { copy(editor = editor?.reducer()) }
    }

    private fun updateSuggestionAdd(reducer: SuggestionAddUi.() -> SuggestionAddUi) {
        updateState { copy(suggestionAdd = suggestionAdd.reducer()) }
    }
}
