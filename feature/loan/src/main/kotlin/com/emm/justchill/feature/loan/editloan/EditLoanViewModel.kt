package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.UpdateLoanUseCase
import com.emm.justchill.core.domain.loan.namesTheReader
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.loan.editor.EditorWrite
import com.emm.justchill.feature.loan.editor.EditorWriteFailure
import com.emm.justchill.feature.loan.editor.toSaveFailure
import com.emm.justchill.feature.loan.personchooser.spellingOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

class EditLoanViewModel(
    loanId: String,
    private val loanRepository: LoanRepository,
    private val loanPaymentRepository: LoanPaymentRepository,
    private val personBalanceRepository: PersonBalanceRepository,
    private val updateLoan: UpdateLoanUseCase,
    private val loanUndoRepository: LoanUndoRepository,
    todayFlow: TodayFlow,
) : MviViewModel<EditLoanUiState, EditLoanIntent, EditLoanEffect>(EditLoanUiState(today = todayFlow.today())) {

    private val editedId: LoanId = LoanId(loanId)
    private val loanRead: RestartableRead = RestartableRead(::readLoan)
    private var isLeaving: Boolean = false

    init {
        todayFlow()
            .onEach { today: LocalDate -> updateState { copy(today = today) } }
            .launchSafeIn(onError = { null })
    }

    override fun onIntent(intent: EditLoanIntent) {
        if (isLeaving) return
        if (currentState.editing != null) loanRead.restartIfStopped()
        when (intent) {
            is EditLoanIntent.LoanEdit -> updateUnlessWriting { after(intent) }
            is EditLoanIntent.FieldTold -> updateState { withEditing { following(intent) } }
            is EditLoanIntent.SheetRequested -> updateUnlessWriting { opening(intent.sheet) }
            EditLoanIntent.SheetDismissed -> updateState { withEditing { withoutSheet() } }
            EditLoanIntent.SaveClicked -> saveChanges()
            EditLoanIntent.DeleteClicked -> deleteLoan()
            EditLoanIntent.BackClicked -> leaveOrAsk()
            EditLoanIntent.LeaveConfirmed -> leave()
            EditLoanIntent.RetryClicked -> readAgain()
        }
    }

    private fun readLoan(): Job = combine(
        loanRepository.byId(editedId),
        loanPaymentRepository.byLoan(editedId),
        personBalanceRepository.balancesInBothDirections(),
        ::ReadLoan,
    )
        .onEach { read: ReadLoan -> updateState { copy(page = page.afterReading(read)) } }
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
        if (currentState.page != EditLoanPage.Unreadable(isRetrying = false)) return
        updateState { copy(page = EditLoanPage.Unreadable(isRetrying = true)) }
        loanRead.restartIfStopped()
    }

    private fun saveChanges() {
        val page: EditLoanPage.Editing = currentState.editing ?: return
        when {
            !page.canSave || page.isAskingToLeave -> Unit
            page.isStale -> updateState { withEditing { refusedAsStale() } }
            else -> writeChanges(page)
        }
    }

    private fun writeChanges(page: EditLoanPage.Editing) {
        updateState { withEditing { copy(writing = writing.started(EditorWrite.Save)) } }
        launchSafe(onError = { error -> tellFailure(error, error.toSaveFailure()) }) {
            updateLoan(page.stored, page.edited)
            sendEffect(EditLoanEffect.LoanSaved)
        }
    }

    private fun deleteLoan() {
        val page: EditLoanPage.Editing = currentState.editing ?: return
        if (page.writing.isRunning || page.isAskingToLeave) return
        updateState { withEditing { copy(writing = writing.started(EditorWrite.Delete)) } }
        launchSafe(onError = { error -> tellFailure(error, EditorWriteFailure.NotDeleted) }) {
            val undo: Undo = loanUndoRepository.deleteWithUndo(editedId)
            sendEffect(EditLoanEffect.LoanDeleted(DeletedLoan(page.stored, page.payments.size, undo)))
        }
    }

    private fun tellFailure(error: DomainException, failure: EditorWriteFailure): EditLoanEffect? {
        updateState { withEditing { copy(writing = writing.failedWith(failure)) } }
        if (error is DomainException.NotFound) updateState { copy(page = EditLoanPage.Gone) }
        return null
    }

    private fun leaveOrAsk() {
        val page: EditLoanPage.Editing? = currentState.editing
        when {
            page?.writing?.isRunning == true -> Unit
            page?.hasChanges == true -> updateState { withEditing { copy(sheet = EditLoanSheet.LeaveUnsaved) } }
            else -> sendEffect(EditLoanEffect.NavigateBack)
        }
    }

    private fun leave() {
        if (currentState.editing?.isAskingToLeave != true) return
        isLeaving = true
        updateState { withEditing { copy(sheet = null) } }
        sendEffect(EditLoanEffect.NavigateBack)
    }

    private fun updateUnlessWriting(change: EditLoanPage.Editing.() -> EditLoanPage.Editing) {
        updateState { withEditing { if (writing.isRunning) this else change() } }
    }
}

private fun EditLoanPage.Editing.opening(sheet: EditLoanSheet): EditLoanPage.Editing =
    copy(sheet = sheet, otherPersonName = "", readerRefusals = 0)

internal fun EditLoanPage.Editing.withoutSheet(): EditLoanPage.Editing =
    copy(sheet = null, edits = edits.apartFrom(stored))

private fun EditLoanPage.Editing.after(edit: EditLoanIntent.LoanEdit): EditLoanPage.Editing = when (edit) {
    is EditLoanIntent.AmountTyped -> copy(sheet = null).editedTo(edits.copy(amount = edit.amount))
    is EditLoanIntent.PersonPicked -> naming(edit.name)
    is EditLoanIntent.OtherPersonConfirmed -> typing(edit.name).confirmingThePerson()
    is EditLoanIntent.DayPicked -> editedTo(edits.copy(date = edit.date))
    is EditLoanIntent.NoteChanged -> editedTo(edits.copy(note = edit.note))
    EditLoanIntent.EditsDiscarded -> editedTo(LoanEdits())
}

private fun EditLoanPage.Editing.confirmingThePerson(): EditLoanPage.Editing =
    if (sheet != EditLoanSheet.OtherPerson || otherPersonName.isBlank()) this else naming(typedPerson())

private fun EditLoanPage.Editing.naming(person: String): EditLoanPage.Editing =
    if (namesTheReader(person) && person != stored.personName) {
        copy(readerRefusals = readerRefusals + 1)
    } else {
        copy(sheet = null).editedTo(edits.copy(personName = person))
    }

private fun EditLoanPage.Editing.typedPerson(): String =
    if (personKey(otherPersonName) == stored.personKey) otherPersonName.trim() else people.spellingOf(otherPersonName)

private fun EditLoanPage.Editing.editedTo(edits: LoanEdits): EditLoanPage.Editing =
    copy(edits = edits.apartFrom(stored), writing = writing.withoutFailure())

private fun EditLoanPage.Editing.refusedAsStale(): EditLoanPage.Editing =
    copy(writing = writing.failedWith(EditorWriteFailure.NotSaved))
