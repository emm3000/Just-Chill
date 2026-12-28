package com.emm.justchill.feature.transaction.capture

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.CreateTransactionUseCase
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.feature.transaction.capture.AddTransactionIntent.IgnoredWhileSaving
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@Suppress("LongParameterList")
class AddTransactionViewModel(
    private val createTransaction: CreateTransactionUseCase,
    private val uniqueIdProvider: UniqueIdProvider,
    private val getCategoryOrder: GetCategoryOrderUseCase,
    private val transactionStatsRepository: TransactionStatsRepository,
    private val accountRepository: AccountRepository,
    private val todayFlow: TodayFlow,
    private val clock: Clock,
    private val zone: TimeZone,
    private val savedState: SavedStateHandle,
) : MviViewModel<AddTransactionUiState, AddTransactionIntent, AddTransactionEffect>(
    AddTransactionUiState(today = todayFlow.today()).withDraftIn(savedState),
) {

    init {
        state.onEach(savedState::keepDraftOf).launchSafeIn(onError = { null })
        readCatalog()
    }

    override fun onIntent(intent: AddTransactionIntent) {
        updateState { copy(today = todayFlow.today()) }
        when (intent) {
            is IgnoredWhileSaving -> if (!currentState.isSaving) onMovementIntent(intent)
            AddTransactionIntent.OnSheetDismissed -> updateState { copy(openSheet = null) }
            is AddTransactionIntent.OnPreselected -> preselect(intent)
            AddTransactionIntent.OnRetryClicked -> retryReading()
            AddTransactionIntent.OnResumed -> resendExit()
        }
    }

    private fun onMovementIntent(intent: IgnoredWhileSaving) {
        when (intent) {
            is AddTransactionIntent.OnKeyPressed -> type(intent.key)
            is AddTransactionIntent.OnNoteChange -> updateState { copy(note = intent.value) }
            is AddTransactionIntent.OnTransactionTypeChange -> updateState { copy(transactionType = intent.value) }
            is AddTransactionIntent.OnDateSelected -> updateState { copy(date = intent.value) }
            is AddTransactionIntent.OnAccountSelected -> updateState { copy(accountId = intent.value.accountId) }
            is AddTransactionIntent.OnCategoryPicked -> save(intent.value)
            is AddTransactionIntent.OnSheetRequested -> updateState { copy(openSheet = intent.sheet) }
        }
    }

    private fun type(key: KeypadKey) {
        updateState {
            val next: TypedAmount = typed.after(key)
            val isAnswered: Boolean = attempt is SaveAttempt.Refused && next.money != Money.Zero
            copy(
                typed = next,
                attempt = if (isAnswered) SaveAttempt.None else attempt,
                movementId = movementId.takeIf { next.money == typed.money },
            )
        }
    }

    private fun preselect(request: AddTransactionIntent.OnPreselected) {
        if (currentState.isPreselectConsumed) return
        updateState {
            copy(
                isPreselectConsumed = true,
                transactionType = request.type ?: transactionType,
                accountId = request.accountId?.let(::AccountId) ?: accountId,
            )
        }
    }

    private fun readCatalog() {
        flow { emit(loadOrNull { transactionStatsRepository.lastUsedAccountId() }) }
            .flatMapLatest { lastUsedAccountId: AccountId? ->
                combine(accountRepository.all(), categoryOrders()) { accounts: List<Account>, orders ->
                    PadCatalog.Loaded(accounts, lastUsedAccountId, orders)
                }
            }
            .onEach { loaded: PadCatalog.Loaded -> updateState { copy(catalog = loaded) } }
            .launchSafeIn(
                onError = {
                    updateState {
                        copy(catalog = catalog as? PadCatalog.Loaded ?: PadCatalog.Unread(isRetrying = false))
                    }
                    null
                },
            )
    }

    private fun categoryOrders(): Flow<Map<CategoryType, CategoryOrder>> = todayFlow()
        .map(YearMonth::of)
        .distinctUntilChanged()
        .flatMapLatest { month: YearMonth ->
            val ordersByType: List<Flow<Pair<CategoryType, CategoryOrder>>> = CategoryType.entries.map { type ->
                getCategoryOrder(type, month).map { order: CategoryOrder -> type to order }
            }
            combine(ordersByType) { orders: Array<Pair<CategoryType, CategoryOrder>> -> orders.toMap() }
        }

    private fun retryReading() {
        if (currentState.catalog != PadCatalog.Unread(isRetrying = false)) return
        updateState { copy(catalog = PadCatalog.Unread(isRetrying = true)) }
        readCatalog()
    }

    private fun save(category: SelectableCategory) {
        if (category.categoryType != currentState.transactionType.categoryType) return
        val hasAmount: Boolean = currentState.hasAmount
        val movementId: TransactionId = currentState.movementId ?: TransactionId(uniqueIdProvider.id)
        updateState {
            copy(
                movementId = movementId,
                attempt = if (hasAmount) SaveAttempt.Running else SaveAttempt.Refused(MissingField.Amount),
                attemptCount = attemptCount + 1,
            )
        }
        if (hasAmount) write(movementId, category, occurredAt = chosenMoment())
    }

    private fun chosenMoment(): LocalDateTime {
        val timeOfDay: LocalTime = clock.now().toLocalDateTime(zone).time
        return LocalDateTime(currentState.date ?: todayFlow.today(), timeOfDay)
    }

    private fun write(movementId: TransactionId, category: SelectableCategory, occurredAt: LocalDateTime) {
        launchSafe(
            onError = {
                updateState { copy(attempt = SaveAttempt.Failed) }
                null
            },
        ) {
            val ready: AddTransactionUiState = state.first { it.catalog !is PadCatalog.Loading }
            val account: Account? = ready.accountSelected
            if (account == null) {
                updateState { copy(attempt = ready.attemptWithoutAccount()) }
            } else {
                createTransaction(movementId, ready.toInsert(category, account, occurredAt))
                val movement = SavedMovement(YearMonth.of(occurredAt.date), ready.typed.money, category.name)
                updateState { copy(attempt = SaveAttempt.Done(movement)) }
                sendEffect(AddTransactionEffect.TransactionSaved(movement))
            }
        }
    }

    private fun resendExit() {
        val done: SaveAttempt.Done = currentState.attempt as? SaveAttempt.Done ?: return
        sendEffect(AddTransactionEffect.TransactionSaved(done.movement))
    }
}

private fun AddTransactionUiState.attemptWithoutAccount(): SaveAttempt =
    if (hasNoAccounts) SaveAttempt.Refused(MissingField.Account) else SaveAttempt.Failed

private fun AddTransactionUiState.toInsert(
    category: SelectableCategory,
    account: Account,
    occurredAt: LocalDateTime,
): TransactionInsert = TransactionInsert(
    type = transactionType,
    description = note,
    occurredAt = occurredAt,
    amount = typed.money,
    categoryId = category.categoryId,
    accountId = account.accountId,
)
