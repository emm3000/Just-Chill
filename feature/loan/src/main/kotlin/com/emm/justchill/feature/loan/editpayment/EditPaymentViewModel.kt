package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.UpdateLoanPaymentUseCase
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import com.emm.justchill.feature.loan.editor.toSaveFailure
import com.emm.justchill.feature.loan.totalPaid
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

class EditPaymentViewModel(
    paymentId: String,
    private val loanRepository: LoanRepository,
    private val loanPaymentRepository: LoanPaymentRepository,
    private val updatePayment: UpdateLoanPaymentUseCase,
    private val loanPaymentUndoRepository: LoanPaymentUndoRepository,
    todayFlow: TodayFlow,
) : MviViewModel<EditPaymentUiState, EditPaymentIntent, EditPaymentEffect>(
    EditPaymentUiState(today = todayFlow.today()),
) {

    private val editedId: LoanPaymentId = LoanPaymentId(paymentId)
    private val paymentRead: RestartableRead = RestartableRead(::readPayment)
    private var isLeaving: Boolean = false

    init {
        todayFlow()
            .onEach { today: LocalDate -> updateState { copy(today = today) } }
            .launchSafeIn(onError = { null })
    }

    override fun onIntent(intent: EditPaymentIntent) {
        if (isLeaving) return
        if (currentState.editing != null) paymentRead.restartIfStopped()
        when (intent) {
            is EditPaymentIntent.PaymentEdit -> updateUnlessWriting { after(intent) }
            is EditPaymentIntent.FieldTold -> updateState { withEditing { following(intent) } }
            is EditPaymentIntent.SheetRequested -> updateUnlessWriting { copy(sheet = intent.sheet) }
            EditPaymentIntent.SheetDismissed -> updateState { withEditing { copy(sheet = null) } }
            EditPaymentIntent.SaveClicked -> saveChanges()
            EditPaymentIntent.DeleteClicked -> deletePayment()
            EditPaymentIntent.BackClicked -> leaveOrAsk()
            EditPaymentIntent.LeaveConfirmed -> leave()
            EditPaymentIntent.RetryClicked -> readAgain()
        }
    }

    private fun readPayment(): Job = loanPaymentRepository.byId(editedId)
        .flatMapLatest { stored: LoanPayment? -> if (stored == null) flowOf(null) else readWithItsLoan(stored) }
        .onEach { read: ReadPayment? -> updateState { copy(page = page.afterReading(read)) } }
        .onCompletion { failure: Throwable? ->
            if (failure != null) updateState { withEditing { copy(isStale = true) } }
        }
        .launchSafeIn(
            onError = {
                updateState { copy(page = page.afterFailedRead()) }
                null
            },
        )

    private fun readWithItsLoan(stored: LoanPayment): Flow<ReadPayment?> = combine(
        loanRepository.byId(stored.loanId),
        loanPaymentRepository.byLoan(stored.loanId),
    ) { loan: Loan?, payments: List<LoanPayment> ->
        if (loan == null) return@combine null
        val others: List<LoanPayment> = payments.filter { it.id != stored.id }
        ReadPayment(stored, loan, paidByTheOthers = others.totalPaid())
    }

    private fun readAgain() {
        if (currentState.page != EditPaymentPage.Unreadable(isRetrying = false)) return
        updateState { copy(page = EditPaymentPage.Unreadable(isRetrying = true)) }
        paymentRead.restartIfStopped()
    }

    private fun saveChanges() {
        val page: EditPaymentPage.Editing = currentState.editing ?: return
        when {
            !page.canSave || page.isAskingToLeave -> Unit
            page.isStale -> updateState { withEditing { refusedAsStale() } }
            else -> writeChanges(page)
        }
    }

    private fun writeChanges(page: EditPaymentPage.Editing) {
        updateState { withEditing { copy(writing = writing.started(EditorWrite.Save)) } }
        launchSafe(onError = { error -> tellFailure(error, error.toSaveFailure()) }) {
            updatePayment(page.stored, page.edited)
            sendEffect(EditPaymentEffect.PaymentSaved)
        }
    }

    private fun deletePayment() {
        val page: EditPaymentPage.Editing = currentState.editing ?: return
        if (page.writing.isRunning || page.isAskingToLeave) return
        updateState { withEditing { copy(writing = writing.started(EditorWrite.Delete)) } }
        launchSafe(onError = { error -> tellFailure(error, LoanOrPaymentWriteFailure.NotDeleted) }) {
            val undo: Undo = loanPaymentUndoRepository.deleteWithUndo(editedId)
            sendEffect(EditPaymentEffect.PaymentDeleted(DeletedPayment(page.stored, page.loan, undo)))
        }
    }

    private fun tellFailure(error: DomainException, failure: LoanOrPaymentWriteFailure): EditPaymentEffect? {
        updateState { withEditing { copy(writing = writing.failedWith(failure)) } }
        if (error is DomainException.NotFound) updateState { copy(page = EditPaymentPage.Gone) }
        return null
    }

    private fun leaveOrAsk() {
        val page: EditPaymentPage.Editing? = currentState.editing
        when {
            page?.writing?.isRunning == true -> Unit
            page?.hasChanges == true -> updateState { withEditing { copy(sheet = EditPaymentSheet.LeaveUnsaved) } }
            else -> sendEffect(EditPaymentEffect.NavigateBack)
        }
    }

    private fun leave() {
        if (currentState.editing?.isAskingToLeave != true) return
        isLeaving = true
        updateState { withEditing { copy(sheet = null) } }
        sendEffect(EditPaymentEffect.NavigateBack)
    }

    private fun updateUnlessWriting(change: EditPaymentPage.Editing.() -> EditPaymentPage.Editing) {
        updateState { withEditing { if (writing.isRunning) this else change() } }
    }
}

private fun EditPaymentPage.Editing.after(edit: EditPaymentIntent.PaymentEdit): EditPaymentPage.Editing = when (edit) {
    is EditPaymentIntent.AmountTyped -> copy(sheet = null).editedTo(edits.copy(amount = edit.amount))
    is EditPaymentIntent.MethodPicked -> copy(sheet = null).editedTo(edits.copy(method = edit.method))
    is EditPaymentIntent.DayPicked -> editedTo(edits.copy(date = edit.date))
    EditPaymentIntent.EditsDiscarded -> editedTo(PaymentEdits())
}

private fun EditPaymentPage.Editing.editedTo(edits: PaymentEdits): EditPaymentPage.Editing =
    copy(edits = edits.apartFrom(stored), writing = writing.withoutFailure())

private fun EditPaymentPage.Editing.refusedAsStale(): EditPaymentPage.Editing =
    copy(writing = writing.failedWith(LoanOrPaymentWriteFailure.NotSaved))
