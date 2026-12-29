package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.category.ordersByType
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.domain.transaction.UpdateTransactionUseCase
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

class EditTransactionViewModel(
    transactionId: String,
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val getCategoryOrder: GetCategoryOrderUseCase,
    private val updateTransaction: UpdateTransactionUseCase,
    private val transactionUndoRepository: TransactionUndoRepository,
    private val todayFlow: TodayFlow,
) : MviViewModel<EditTransactionUiState, EditTransactionIntent, EditTransactionEffect>(
    EditTransactionUiState(today = todayFlow.today()),
) {

    private val editedId: TransactionId = TransactionId(transactionId)
    private val movementRead: RestartableRead = RestartableRead(::readMovement)
    private var isLeaving: Boolean = false

    init {
        todayFlow()
            .onEach { today: LocalDate -> updateState { copy(today = today) } }
            .launchSafeIn(onError = { null })
    }

    override fun onIntent(intent: EditTransactionIntent) {
        if (isLeaving) return
        if (currentState.editing != null) movementRead.restartIfStopped()
        when (intent) {
            is EditTransactionIntent.MovementEdit -> updateUnlessWriting { after(intent) }

            is EditTransactionIntent.CategoryCreated -> pickOnceRead(intent)

            is EditTransactionIntent.SheetTold -> updateState { withEditing { following(intent) } }

            is EditTransactionIntent.SheetRequested -> updateUnlessWriting { copy(sheet = intent.sheet) }

            EditTransactionIntent.SaveClicked -> saveChanges()

            EditTransactionIntent.DeleteClicked -> deleteMovement()

            EditTransactionIntent.SplitClicked ->
                if (currentState.editing?.canSplit == true) sendEffect(EditTransactionEffect.OpenSplit)

            EditTransactionIntent.BackClicked -> leaveOrAsk()

            EditTransactionIntent.LeaveConfirmed -> leave()

            EditTransactionIntent.RetryClicked -> readAgain()
        }
    }

    private fun readMovement(): Job = combine(
        transactionRepository.observeTotals().map { transactionRepository.find(editedId) },
        accountRepository.all(),
        getCategoryOrder.ordersByType(todayFlow()),
    ) { stored: Transaction?, accounts: List<Account>, orders: Map<CategoryType, CategoryOrder> ->
        ReadMovement(stored, accounts, orders.values.flatMap(CategoryOrder::categories).map(Category::toSelectable))
    }
        .onEach { read: ReadMovement -> updateState { copy(page = page.afterReading(read)) } }
        .onCompletion { failure: Throwable? ->
            if (failure != null) updateState { withEditing { copy(isStale = true) } }
        }
        .launchSafeIn(
            onError = {
                updateState { copy(page = page.afterFailedRead()) }
                null
            },
        )

    private fun readAgain() {
        if (currentState.page != EditTransactionPage.Unreadable(isRetrying = false)) return
        updateState { copy(page = EditTransactionPage.Unreadable(isRetrying = true)) }
        movementRead.restartIfStopped()
    }

    private fun pickOnceRead(created: EditTransactionIntent.CategoryCreated) {
        launchSafe(onError = { null }) {
            state.first { it.page is EditTransactionPage.Editing }
            updateUnlessWriting { after(EditTransactionIntent.CategoryPicked(created.category)) }
        }
    }

    private fun saveChanges() {
        val page: EditTransactionPage.Editing = currentState.editing ?: return
        when {
            !page.canSave || page.isAskingToLeave -> Unit
            page.isStale -> updateState { withEditing { refusedAsStale() } }
            else -> writeChanges(page)
        }
    }

    private fun writeChanges(page: EditTransactionPage.Editing) {
        updateState { withEditing { copy(writing = writing.started(EditorWrite.Save)) } }
        launchSafe(onError = { error -> tellFailure(error, error.toSaveFailure()) }) {
            val stored: Transaction =
                transactionRepository.find(editedId) ?: throw DomainException.NotFound("Transaction")
            updateTransaction(stored, page.copy(stored = stored).edited)
            sendEffect(EditTransactionEffect.MovementSaved)
        }
    }

    private fun deleteMovement() {
        val page: EditTransactionPage.Editing = currentState.editing ?: return
        if (page.writing.isRunning || page.isAskingToLeave) return
        updateState { withEditing { copy(writing = writing.started(EditorWrite.Delete)) } }
        launchSafe(onError = { error -> tellFailure(error, MovementWriteFailure.NotDeleted) }) {
            val undo: Undo = transactionUndoRepository.deleteWithUndo(editedId)
            sendEffect(EditTransactionEffect.MovementDeleted(page.deletedWith(undo)))
        }
    }

    private fun tellFailure(error: DomainException, failure: MovementWriteFailure): EditTransactionEffect? {
        updateState { withEditing { copy(writing = writing.failedWith(failure)) } }
        if (error is DomainException.NotFound) updateState { copy(page = EditTransactionPage.Gone) }
        return null
    }

    private fun leaveOrAsk() {
        val page: EditTransactionPage.Editing? = currentState.editing
        when {
            page?.writing?.isRunning == true -> Unit
            page?.hasChanges == true -> updateState { withEditing { copy(sheet = EditTransactionSheet.LeaveUnsaved) } }
            else -> sendEffect(EditTransactionEffect.NavigateBack)
        }
    }

    private fun leave() {
        if (currentState.editing?.isAskingToLeave != true) return
        isLeaving = true
        updateState { withEditing { copy(sheet = null) } }
        sendEffect(EditTransactionEffect.NavigateBack)
    }

    private fun updateUnlessWriting(change: EditTransactionPage.Editing.() -> EditTransactionPage.Editing) {
        updateState { withEditing { if (writing.isRunning) this else change() } }
    }
}

private fun EditTransactionPage.Editing.after(edit: EditTransactionIntent.MovementEdit): EditTransactionPage.Editing =
    when (edit) {
        is EditTransactionIntent.AmountTyped -> copy(sheet = null).editedTo(edits.copy(amount = edit.amount))

        is EditTransactionIntent.CategoryPicked ->
            copy(sheet = null).editedTo(edits.copy(category = CategoryEdit.Picked(edit.category)))

        EditTransactionIntent.CategoryRemoved ->
            copy(sheet = null).editedTo(edits.copy(category = CategoryEdit.Removed(type)))

        is EditTransactionIntent.AccountPicked -> copy(sheet = null).editedTo(edits.copy(accountId = edit.accountId))

        is EditTransactionIntent.DayPicked -> editedTo(edits.copy(date = edit.date))

        EditTransactionIntent.EditsDiscarded -> editedTo(MovementEdits())
    }

private fun EditTransactionPage.Editing.editedTo(edits: MovementEdits): EditTransactionPage.Editing =
    copy(edits = edits.apartFrom(stored), writing = writing.withoutFailure())

private fun EditTransactionPage.Editing.refusedAsStale(): EditTransactionPage.Editing =
    copy(writing = writing.failedWith(MovementWriteFailure.NotSaved))

private fun EditTransactionPage.Editing.deletedWith(undo: Undo): DeletedMovement = DeletedMovement(
    type = stored.type,
    note = stored.description,
    categoryName = categories.find { it.categoryId == stored.categoryId }?.name,
    amount = stored.amount,
    undo = undo,
)

private fun DomainException.toSaveFailure(): MovementWriteFailure {
    val isDayAhead: Boolean = this is DomainException.ValidationError && code == ValidationCode.DateInTheFuture
    return if (isDayAhead) MovementWriteFailure.DayAhead else MovementWriteFailure.NotSaved
}
