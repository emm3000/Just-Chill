package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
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
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.transaction.split.SplitOffer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

@Suppress("LongParameterList")
class EditTransactionViewModel(
    transactionId: String,
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val updateTransaction: UpdateTransactionUseCase,
    private val transactionUndoRepository: TransactionUndoRepository,
    todayFlow: TodayFlow,
) : MviViewModel<EditTransactionUiState, EditTransactionIntent, EditTransactionEffect>(
    EditTransactionUiState(today = todayFlow.today()),
) {

    private val editedId: TransactionId = TransactionId(transactionId)
    private val movementRead: RestartableRead = RestartableRead(::readMovement)

    init {
        todayFlow()
            .onEach { today: LocalDate -> updateState { copy(today = today) } }
            .launchSafeIn(onError = { null })
    }

    override fun onIntent(intent: EditTransactionIntent) {
        if (editing() != null) movementRead.restartIfStopped()
        when (intent) {
            is EditTransactionIntent.MovementEdit -> updateUnlessWriting { after(intent) }
            is EditTransactionIntent.CategoryCreated -> pickOnceRead(intent)
            is EditTransactionIntent.SheetRequested -> updateUnlessWriting { copy(sheet = intent.sheet) }
            EditTransactionIntent.SheetDismissed -> updateEditing { copy(sheet = null) }
            EditTransactionIntent.SaveClicked -> saveChanges()
            EditTransactionIntent.DeleteClicked -> deleteMovement()
            EditTransactionIntent.SplitClicked -> openSplit()
            EditTransactionIntent.BackClicked -> leaveOrAsk()
            EditTransactionIntent.LeaveConfirmed -> leave()
            EditTransactionIntent.RetryClicked -> readAgain()
        }
    }

    private fun readMovement(): Job = combine(
        transactionRepository.observeTotals().map { transactionRepository.find(editedId) },
        accountRepository.all(),
        categoryRepository.all(),
    ) { stored: Transaction?, accounts: List<Account>, categories: List<Category> ->
        ReadMovement(stored, accounts, categories.map(Category::toSelectable))
    }
        .onEach { read: ReadMovement -> updateState { copy(page = page.afterReading(read)) } }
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
        val page: EditTransactionPage.Editing = editing() ?: return
        if (!page.canSave) return
        updateEditing { copy(writing = writing.started(MovementWrite.Save)) }
        launchSafe(onError = { error -> tellFailure(error, error.toSaveFailure()) }) {
            updateTransaction(page.stored, page.edited)
            sendEffect(EditTransactionEffect.MovementSaved)
        }
    }

    private fun deleteMovement() {
        val page: EditTransactionPage.Editing = editing() ?: return
        if (page.writing.isRunning) return
        updateEditing { copy(writing = writing.started(MovementWrite.Delete)) }
        launchSafe(onError = { error -> tellFailure(error, MovementWriteFailure.NotDeleted) }) {
            val undo: Undo = transactionUndoRepository.deleteWithUndo(editedId)
            sendEffect(EditTransactionEffect.MovementDeleted(page.deletedWith(undo)))
        }
    }

    private fun tellFailure(error: DomainException, failure: MovementWriteFailure): EditTransactionEffect? {
        updateEditing { copy(writing = writing.failedWith(failure)) }
        if (error is DomainException.NotFound) updateState { copy(page = EditTransactionPage.Gone) }
        return null
    }

    private fun openSplit() {
        val page: EditTransactionPage.Editing = editing() ?: return
        val canSplit: Boolean = page.splitOffer == SplitOffer.Ready && !page.writing.isRunning
        if (canSplit) sendEffect(EditTransactionEffect.OpenSplit)
    }

    private fun leaveOrAsk() {
        val page: EditTransactionPage.Editing? = editing()
        when {
            page?.writing?.isRunning == true -> Unit
            page?.hasChanges == true -> updateEditing { copy(sheet = EditTransactionSheet.LeaveUnsaved) }
            else -> sendEffect(EditTransactionEffect.NavigateBack)
        }
    }

    private fun leave() {
        if (editing()?.sheet != EditTransactionSheet.LeaveUnsaved) return
        updateEditing { copy(sheet = null) }
        sendEffect(EditTransactionEffect.NavigateBack)
    }

    private fun editing(): EditTransactionPage.Editing? = currentState.page as? EditTransactionPage.Editing

    private fun updateUnlessWriting(change: EditTransactionPage.Editing.() -> EditTransactionPage.Editing) {
        updateEditing { if (writing.isRunning) this else change() }
    }

    private fun updateEditing(change: EditTransactionPage.Editing.() -> EditTransactionPage.Editing) {
        updateState { if (page is EditTransactionPage.Editing) copy(page = page.change()) else this }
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

        is EditTransactionIntent.NoteChanged -> editedTo(edits.copy(note = edit.note))

        EditTransactionIntent.EditsDiscarded -> editedTo(MovementEdits())
    }

private fun EditTransactionPage.Editing.editedTo(edits: MovementEdits): EditTransactionPage.Editing =
    copy(edits = edits, writing = writing.withoutFailure())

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
