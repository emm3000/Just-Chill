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
                readErrorIfShown(error)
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
                readErrorIfShown(error)
            },
        )

    private fun readErrorIfShown(error: DomainException): AccountsEffect? =
        if (isShown) AccountsEffect.ShowReadError(error.toUserMessage()) else null

    private fun onScreenVisibilityChanged(isShown: Boolean) {
        this.isShown = isShown
        if (isShown) readAgainWhatFailed()
    }

    private fun readAgainWhatFailed() {
        if (currentState.hasReadFailed && !monthRead.isActive) monthRead = readMonth()
        if (currentState.loans.hasReadFailed && !loansRead.isActive) loansRead = readLoans()
    }

    override fun onIntent(intent: AccountsIntent) {
        when (intent) {
            is AccountsIntent.ScreenVisibilityChanged -> onScreenVisibilityChanged(intent.isShown)

            is AccountsIntent.OnEditClick -> updateState {
                copy(pendingEdit = intent.account, editName = intent.account.name)
            }

            is AccountsIntent.OnEditNameChange -> updateState { copy(editName = intent.value) }

            AccountsIntent.OnEditDismiss -> updateState { copy(pendingEdit = null, editName = "") }

            AccountsIntent.OnEditConfirm -> confirmEdit()

            is AccountsIntent.OnDeleteClick -> updateState { copy(pendingDelete = intent.account) }

            AccountsIntent.OnDeleteDismiss -> updateState { copy(pendingDelete = null) }

            AccountsIntent.OnDeleteConfirm -> confirmDelete()
        }
    }

    private fun confirmEdit() = launchSafe(
        onError = { e ->
            updateState { copy(pendingEdit = null, editName = "") }
            AccountsEffect.ShowMessage(e.toUserMessage())
        },
    ) {
        val target = currentState.pendingEdit ?: return@launchSafe
        val newName = currentState.editName
        updateAccount(
            accountId = target.accountId,
            account = AccountUpsert(
                accountId = target.accountId,
                name = newName,
                type = target.type,
            ),
        )
        updateState { copy(pendingEdit = null, editName = "") }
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
