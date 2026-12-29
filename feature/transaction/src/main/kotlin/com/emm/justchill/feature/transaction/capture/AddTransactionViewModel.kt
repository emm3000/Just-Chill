package com.emm.justchill.feature.transaction.capture

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.CreateAccountUseCase
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.CreateTransactionUseCase
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.amount.toTypedAmount
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.feature.transaction.TakenBackMovement
import com.emm.justchill.feature.transaction.capture.AddTransactionIntent.IgnoredWhileSaving
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val LAST_USED_ACCOUNT_UNREAD: String =
    "could not read the last used account; the pad opens without suggesting it"

internal const val TIME_TO_READ_ALREADY_NOTED_MS: Long = 1_500L

class AddTransactionViewModel(
    private val createTransaction: CreateTransactionUseCase,
    private val createAccount: CreateAccountUseCase,
    private val uniqueIdProvider: UniqueIdProvider,
    private val getCategoryOrder: GetCategoryOrderUseCase,
    private val transactionStatsRepository: TransactionStatsRepository,
    private val accountRepository: AccountRepository,
    private val todayFlow: TodayFlow,
    private val clock: Clock,
    private val zone: TimeZone,
    private val savedState: SavedStateHandle,
    private val logger: DiagnosticsLogger,
) : MviViewModel<AddTransactionUiState, AddTransactionIntent, AddTransactionEffect>(
    AddTransactionUiState(today = todayFlow.today()).withDraftIn(savedState),
) {

    init {
        state.onEach(savedState::keepDraftOf).launchSafeIn(onError = { null })
        todayFlow()
            .onEach { today: LocalDate -> updateState { copy(today = today) } }
            .launchSafeIn(onError = { null })
        readCatalog()
        if (currentState.isAskedForAnotherTooSoon) offerAnotherOnceTold()
    }

    override fun onIntent(intent: AddTransactionIntent) {
        updateState { copy(today = todayFlow.today()) }
        when (intent) {
            is IgnoredWhileSaving -> if (!currentState.isSaving) onMovementIntent(intent)
            AddTransactionIntent.OnSheetDismissed -> updateState { copy(openSheet = null) }
            is AddTransactionIntent.OnPreselected -> openWith { preselecting(intent) }
            is AddTransactionIntent.OnPadRequested -> updateState { requestedOn(intent.type) }
            is AddTransactionIntent.OnTakenBack -> openWith { bringingBack(intent.movement) }
            AddTransactionIntent.OnRetryClicked -> retryReading()
            AddTransactionIntent.OnResumed -> resendExit()
        }
    }

    private fun onMovementIntent(intent: IgnoredWhileSaving) {
        when (intent) {
            is AddTransactionIntent.OnKeyPressed -> updateState { typing(intent.key) }
            is AddTransactionIntent.OnNoteChange -> updateState { copy(note = intent.value) }
            is AddTransactionIntent.OnTransactionTypeChange -> updateState { copy(transactionType = intent.value) }
            is AddTransactionIntent.OnDateSelected -> updateState { copy(date = intent.value) }
            is AddTransactionIntent.OnAccountSelected -> updateState { copy(accountId = intent.value.accountId) }
            is AddTransactionIntent.OnAccountSuggested -> addAccount(intent.value)
            is AddTransactionIntent.OnCategoryPicked -> save(intent.value)
            AddTransactionIntent.OnNoCategoryPicked -> save(category = null)
            is AddTransactionIntent.OnSheetRequested -> updateState { opening(intent.sheet) }
        }
    }

    private fun openWith(draft: AddTransactionUiState.() -> AddTransactionUiState) {
        if (!currentState.isPreselectConsumed) updateState(draft)
    }

    private fun addAccount(suggestion: AccountSuggestion) {
        if (currentState.accountAdd.progress == AccountAddProgress.Adding) return
        updateState { copy(accountAdd = accountAdd.started()) }
        launchSafe(
            onError = {
                updateState { copy(accountAdd = accountAdd.failed()) }
                null
            },
        ) {
            val added: AccountId = createAccount(name = suggestion.name, type = suggestion.type)
            updateState { paying(added) }
        }
    }

    private fun readCatalog() {
        flow { emit(loadOrNull(logger, LAST_USED_ACCOUNT_UNREAD, transactionStatsRepository::lastUsedAccountId)) }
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

    private fun save(category: SelectableCategory?) {
        if (category != null && category.categoryType != currentState.transactionType.categoryType) return
        if (currentState.isAskedForAnotherTooSoon) return updateState { copy(openSheet = null) }
        val hasAmount: Boolean = currentState.hasAmount
        val movementId: TransactionId = currentState.movementId ?: TransactionId(uniqueIdProvider.id)
        updateState {
            copy(
                movementId = movementId,
                attempt = if (hasAmount) SaveAttempt.Running else SaveAttempt.Refused(MissingField.Amount),
                attemptCount = attemptCount + 1,
                openSheet = null,
            )
        }
        if (hasAmount) write(movementId, category, occurredAt = chosenMoment())
    }

    private fun chosenMoment(): LocalDateTime {
        val timeOfDay: LocalTime = currentState.takenBackTime ?: clock.now().toLocalDateTime(zone).time
        return LocalDateTime(currentState.date ?: todayFlow.today(), timeOfDay)
    }

    private fun write(movementId: TransactionId, category: SelectableCategory?, occurredAt: LocalDateTime) {
        launchSafe(
            onError = { error: DomainException ->
                updateState { refusedWith(error) }
                if (currentState.isAskedForAnotherTooSoon) offerAnotherOnceTold()
                null
            },
        ) {
            val ready: AddTransactionUiState = state.first { it.catalog !is PadCatalog.Loading }
            val account: Account? = ready.accountSelected
            if (account == null) {
                updateState { unsaved(ready.attemptWithoutAccount()) }
            } else {
                val written: TransactionInsert = ready.toInsert(category, account, occurredAt)
                createTransaction(movementId, written)
                val movement = SavedMovement(
                    month = YearMonth.of(occurredAt.date),
                    amount = written.amount,
                    categoryName = category?.name,
                    undoable = UndoableSave(movementId, written),
                )
                updateState { requestedType?.let(::emptiedOn) ?: copy(attempt = SaveAttempt.Done(movement)) }
                sendEffect(AddTransactionEffect.TransactionSaved(movement))
            }
        }
    }

    private fun offerAnotherOnceTold() {
        launchSafe(onError = { null }) {
            state.first { it.catalog is PadCatalog.Loaded }
            delay(TIME_TO_READ_ALREADY_NOTED_MS)
            updateState {
                if (attempt !is SaveAttempt.AlreadyNoted) return@updateState this
                copy(attempt = SaveAttempt.AlreadyNoted(canNoteAnother = true))
            }
        }
    }

    private fun resendExit() {
        val done: SaveAttempt.Done = currentState.attempt as? SaveAttempt.Done ?: return
        sendEffect(AddTransactionEffect.TransactionSaved(done.movement))
    }
}

private fun AddTransactionUiState.typing(key: KeypadKey): AddTransactionUiState {
    val next: TypedAmount = typed.after(key)
    val isAnswered: Boolean = when (attempt) {
        is SaveAttempt.Refused -> next.money != Money.Zero
        is SaveAttempt.AlreadyNoted -> next.money != typed.money
        SaveAttempt.None, SaveAttempt.Running, SaveAttempt.Failed, is SaveAttempt.Done -> false
    }
    return copy(
        typed = next,
        attempt = if (isAnswered) SaveAttempt.None else attempt,
        movementId = movementId.takeIf { next.money == typed.money },
    )
}

private fun AddTransactionUiState.refusedWith(error: DomainException): AddTransactionUiState {
    val isAlreadyNoted: Boolean =
        error is DomainException.ValidationError && error.code == ValidationCode.MovementAlreadyNoted
    return if (isAlreadyNoted) {
        unsaved(SaveAttempt.AlreadyNoted(canNoteAnother = false)).copy(movementId = null)
    } else {
        unsaved(SaveAttempt.Failed)
    }
}

private fun AddTransactionUiState.preselecting(request: AddTransactionIntent.OnPreselected): AddTransactionUiState =
    copy(
        isPreselectConsumed = true,
        transactionType = request.type ?: transactionType,
    )

private fun AddTransactionUiState.bringingBack(movement: TakenBackMovement): AddTransactionUiState = copy(
    isPreselectConsumed = true,
    transactionType = movement.type,
    typed = Money(movement.cents).toTypedAmount(),
    accountId = AccountId(movement.accountId),
    date = movement.occurredAt.date,
    takenBackTime = movement.occurredAt.time,
    note = movement.note,
)

private fun AddTransactionUiState.paying(accountId: AccountId): AddTransactionUiState = copy(
    accountId = accountId,
    accountAdd = accountAdd.finished(),
    openSheet = openSheet.takeIf { sheet: AddTransactionSheet? -> sheet != AddTransactionSheet.Account },
)

private fun AddTransactionUiState.opening(sheet: AddTransactionSheet): AddTransactionUiState =
    copy(openSheet = sheet, accountAdd = accountAdd.withoutFailure())

private fun AddTransactionUiState.attemptWithoutAccount(): SaveAttempt =
    if (hasNoAccounts) SaveAttempt.Refused(MissingField.Account) else SaveAttempt.Failed

private fun AddTransactionUiState.toInsert(
    category: SelectableCategory?,
    account: Account,
    occurredAt: LocalDateTime,
): TransactionInsert = TransactionInsert(
    type = transactionType,
    description = note,
    occurredAt = occurredAt,
    amount = typed.money,
    categoryId = category?.categoryId,
    accountId = account.accountId,
)
