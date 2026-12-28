package com.emm.justchill.feature.account

import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.account.DeleteAccountUseCase
import com.emm.justchill.core.domain.account.UpdateAccountUseCase
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.loan.owingNames
import com.emm.justchill.core.presentation.loan.totalOwedFormatted
import com.emm.justchill.core.presentation.loan.totalOwedIsPositive
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

class AccountsViewModel(
    accountRepository: AccountRepository,
    transactionRepository: TransactionRepository,
    private val loanRepository: LoanRepository,
    private val updateAccount: UpdateAccountUseCase,
    private val deleteAccount: DeleteAccountUseCase,
    todayFlow: TodayFlow,
) : MviViewModel<AccountsUiState, AccountsIntent, AccountsEffect>(
    AccountsUiState(month = YearMonth.of(todayFlow.today())),
) {

    private val month: StateFlow<YearMonth> = todayFlow()
        .map { YearMonth.of(it) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialState.month)

    private val monthSlices: Flow<AccountsMonthSlice> = month
        .flatMapLatest { current: YearMonth ->
            combine(
                accountRepository.all(),
                transactionRepository.allInRange(current.startInclusiveDay(), current.endExclusiveDay()),
            ) { accounts: List<Account>, transactions: List<Transaction> ->
                accountsMonthSlice(accounts, transactions, current)
            }
        }

    private var isShown: Boolean = true
    private var untoldReadFailures: Set<String> = emptySet()
    private var monthRead: Job = readMonth()
    private var loansRead: Job = readLoans()

    private fun readMonth(): Job = monthSlices
        .onEach { slice ->
            updateState {
                copy(
                    month = slice.month,
                    isLoaded = true,
                    hasReadFailed = false,
                    accounts = slice.accounts,
                    monthSpent = slice.spent,
                    monthIncome = slice.income,
                    monthNet = slice.net,
                    monthNetIsPositive = slice.netIsPositive,
                )
            }
        }
        .launchSafeIn(
            onError = { error: DomainException ->
                updateState { copy(hasReadFailed = true) }
                tellReadFailure(error)
            },
        )

    private fun readLoans(): Job = loanRepository.balancesByPerson()
        .onEach { balances ->
            updateState {
                copy(
                    loans = LoansTotalUi(
                        isLoaded = true,
                        totalOwed = balances.totalOwedFormatted(),
                        totalOwedIsPositive = balances.totalOwedIsPositive(),
                        people = balances.owingNames(),
                    ),
                )
            }
        }
        .launchSafeIn(
            onError = { error: DomainException ->
                updateState { copy(loans = loans.copy(hasReadFailed = true)) }
                tellReadFailure(error)
            },
        )

    private fun tellReadFailure(error: DomainException): AccountsEffect? {
        val message: String = error.toUserMessage()
        val isUnderTheEditDialog: Boolean = isShown && currentState.edit != null
        if (isUnderTheEditDialog) untoldReadFailures += message
        return if (isShown && !isUnderTheEditDialog) AccountsEffect.ShowReadError(message) else null
    }

    private fun onScreenVisibilityChanged(isShown: Boolean) {
        this.isShown = isShown
        if (isShown) readAgainWhatFailed() else untoldReadFailures = emptySet()
    }

    private fun readAgainWhatFailed() {
        if (currentState.hasReadFailed && !monthRead.isActive) monthRead = readMonth()
        if (currentState.loans.hasReadFailed && !loansRead.isActive) loansRead = readLoans()
    }

    override fun onIntent(intent: AccountsIntent) {
        when (intent) {
            is AccountsIntent.ScreenVisibilityChanged -> onScreenVisibilityChanged(intent.isShown)
            is AccountsIntent.OnEditClick -> updateState { copy(edit = AccountEditUi(intent.account)) }
            is AccountsIntent.OnEditNameChange -> updateEdit { copy(name = intent.value, failureMessage = null) }
            AccountsIntent.OnEditDismiss -> if (currentState.edit?.isSaving == false) closeEdit()
            AccountsIntent.OnEditConfirm -> confirmEdit()
            is AccountsIntent.OnDeleteClick -> updateState { copy(pendingDelete = intent.account) }
            AccountsIntent.OnDeleteDismiss -> updateState { copy(pendingDelete = null) }
            AccountsIntent.OnDeleteConfirm -> confirmDelete()
        }
    }

    private fun updateEdit(reducer: AccountEditUi.() -> AccountEditUi) {
        updateState { copy(edit = edit?.reducer()) }
    }

    private fun confirmEdit() {
        val edit: AccountEditUi = currentState.edit ?: return
        if (edit.isSaving) return
        updateEdit { copy(isSaving = true, failureMessage = null) }
        launchSafe(
            onError = { error: DomainException ->
                updateEdit { withFailure(error.toUserMessage()) }
                null
            },
        ) {
            updateAccount(
                accountId = edit.account.accountId,
                account = AccountUpsert(
                    accountId = edit.account.accountId,
                    name = edit.name,
                    type = edit.account.type,
                ),
            )
            closeEdit()
        }
    }

    private fun closeEdit() {
        updateState { copy(edit = null) }
        untoldReadFailures.forEach { message: String -> sendEffect(AccountsEffect.ShowReadError(message)) }
        untoldReadFailures = emptySet()
    }

    private fun confirmDelete() = launchSafe(
        onError = { e ->
            updateState { copy(pendingDelete = null) }
            AccountsEffect.ShowMessage(e.toUserMessage())
        },
    ) {
        val target = currentState.pendingDelete ?: return@launchSafe
        deleteAccount(target.accountId)
        updateState { copy(pendingDelete = null) }
    }
}
