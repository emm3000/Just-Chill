package com.emm.justchill.feature.loan.addpayment

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PersonPayment
import com.emm.justchill.core.domain.loan.PersonPaymentInsert
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.loan.RegisterPersonPaymentUseCase
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.amount.onceAlreadyNotedIsRead
import com.emm.justchill.core.presentation.amount.toTypedAmount
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.loan.AddPaymentRoute
import com.emm.justchill.feature.loan.TakenBackPayment
import com.emm.justchill.feature.loan.addpayment.AddPaymentIntent.IgnoredWhileSaving
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class AddPaymentViewModel(
    private val route: AddPaymentRoute,
    private val registerPayment: RegisterPersonPaymentUseCase,
    private val uniqueIdProvider: UniqueIdProvider,
    private val personPaymentRepository: PersonPaymentRepository,
    private val loanPaymentRepository: LoanPaymentRepository,
    private val loanPaymentUndoRepository: LoanPaymentUndoRepository,
    private val todayFlow: TodayFlow,
    private val clock: Clock,
    private val zone: TimeZone,
    private val savedState: SavedStateHandle,
) : MviViewModel<AddPaymentUiState, AddPaymentIntent, AddPaymentEffect>(
    AddPaymentUiState(today = todayFlow.today(), personName = route.personName, direction = route.direction)
        .bringingBack(route.takenBack)
        .withDraftIn(savedState),
) {

    private val loansRead: RestartableRead = RestartableRead(::readLoans)

    init {
        state.onEach(savedState::keepDraftOf).launchSafeIn(onError = { null })
        todayFlow()
            .onEach { today: LocalDate -> updateState { copy(today = today) } }
            .launchSafeIn(onError = { null })
        state.map { it.isWaitingUnderItsWords }
            .onceAlreadyNotedIsRead(::offerAnother)
            .launchSafeIn(onError = { null })
        tellIfItWasNotedBeforeDying()
    }

    override fun onIntent(intent: AddPaymentIntent) {
        updateState { copy(today = todayFlow.today()) }
        when (intent) {
            is IgnoredWhileSaving -> if (!currentState.isSaving) onDraftIntent(intent)
            is AddPaymentIntent.OnNoteChange -> updateState { typingNote(intent.value) }
            is AddPaymentIntent.OnNoteClosed -> updateState { closingNote(intent.value) }
            AddPaymentIntent.OnSheetDismissed -> updateState { copy(openSheet = null) }
            AddPaymentIntent.OnRetryClicked -> retryReading()
            AddPaymentIntent.OnResumed -> comeOnScreen()
            AddPaymentIntent.OnPaused -> updateState { copy(isOnScreen = false) }
        }
    }

    private fun onDraftIntent(intent: IgnoredWhileSaving) {
        when (intent) {
            is AddPaymentIntent.OnKeyPressed -> updateState { changingAmount(typed.after(intent.key)) }
            AddPaymentIntent.OnWholeBalancePicked -> updateState { changingAmount(balance.toTypedAmount()) }
            AddPaymentIntent.OnHalfPicked -> updateState { changingAmount(half.toTypedAmount()) }
            is AddPaymentIntent.OnMethodSelected -> updateState { copy(method = intent.value) }
            is AddPaymentIntent.OnDateSelected -> updateState { copy(date = intent.value) }
            is AddPaymentIntent.OnSheetRequested -> updateState { copy(openSheet = intent.sheet) }
            AddPaymentIntent.OnSaveClicked -> save()
        }
    }

    private fun readLoans(): Job = personPaymentRepository.loansWithPerson(route.personKey, route.direction)
        .onEach { loans: LoansWithPerson -> updateState { copy(owed = OwedLoans.Loaded(loans)) } }
        .launchSafeIn(
            onError = {
                updateState { copy(owed = owed as? OwedLoans.Loaded ?: OwedLoans.Unread(isRetrying = false)) }
                null
            },
        )

    private fun retryReading() {
        if (currentState.owed != OwedLoans.Unread(isRetrying = false)) return
        updateState { copy(owed = OwedLoans.Unread(isRetrying = true)) }
        loansRead.restartIfStopped()
    }

    private fun save() {
        val payment: PersonPayment = currentState.savablePayment ?: return
        val paymentId: LoanPaymentId = currentState.paymentId ?: LoanPaymentId(uniqueIdProvider.id)
        updateState {
            copy(
                paymentId = paymentId,
                attempt = AddPaymentAttempt.Running(payment.loans),
                attemptCount = attemptCount + 1,
            )
        }
        write(paymentId, currentState.toInsert(payment, paidAt = chosenMoment()))
    }

    private fun chosenMoment(): LocalDateTime {
        val timeOfDay: LocalTime = currentState.takenBackTime ?: clock.now().toLocalDateTime(zone).time
        return LocalDateTime(currentState.pickerDate, timeOfDay)
    }

    private fun write(paymentId: LoanPaymentId, insert: PersonPaymentInsert) {
        launchSafe(
            onError = { error: DomainException ->
                refuse(error)
                null
            },
        ) {
            val written: List<LoanPayment> = registerPayment(paymentId, insert)
            val saved = SavedPayment(
                direction = route.direction,
                amount = insert.payment.amount,
                personName = route.personName,
                undoable = written,
            )
            updateState { copy(attempt = AddPaymentAttempt.Done(saved, shownLoans = insert.payment.loans)) }
            sendEffect(saved.toEffect(loanPaymentUndoRepository))
        }
    }

    private fun refuse(error: DomainException) {
        val refused: AddPaymentAttempt = attemptRefusedWith(error)
        val isAlreadyNoted: Boolean = refused is AddPaymentAttempt.AlreadyNoted
        updateState {
            copy(
                attempt = refused,
                paymentId = paymentId.takeUnless { isAlreadyNoted },
            )
        }
        if (refused == AddPaymentAttempt.LoansChanged) loansRead.restartIfStopped()
    }

    private fun offerAnother() {
        updateState {
            if (!isWaitingUnderItsWords) return@updateState this
            copy(attempt = AddPaymentAttempt.AlreadyNoted(canNoteAnother = true))
        }
    }

    private fun tellIfItWasNotedBeforeDying() {
        val draftId: LoanPaymentId = currentState.paymentId?.takeUnless { currentState.isSaving } ?: return
        launchSafe(onError = { null }) {
            if (loanPaymentRepository.byId(draftId).first() == null) return@launchSafe
            updateState { if (paymentId == draftId && attempt == AddPaymentAttempt.None) toldAsNoted() else this }
        }
    }

    private fun comeOnScreen() {
        updateState { copy(isOnScreen = true) }
        val done: AddPaymentAttempt.Done = currentState.attempt as? AddPaymentAttempt.Done ?: return
        sendEffect(done.payment.toEffect(loanPaymentUndoRepository))
    }
}

private fun SavedPayment.toEffect(undoRepository: LoanPaymentUndoRepository): AddPaymentEffect.PaymentSaved {
    val undo: Undo? = undoable?.let { written: List<LoanPayment> -> Undo { undoRepository.undoSave(written) } }
    return AddPaymentEffect.PaymentSaved(payment = this, undo = undo)
}

private fun attemptRefusedWith(error: DomainException): AddPaymentAttempt =
    when ((error as? DomainException.ValidationError)?.code) {
        ValidationCode.LoansChangedMeanwhile -> AddPaymentAttempt.LoansChanged
        ValidationCode.PaymentAlreadyNoted -> AddPaymentAttempt.AlreadyNoted(canNoteAnother = false)
        else -> AddPaymentAttempt.Failed
    }

private fun AddPaymentUiState.toldAsNoted(): AddPaymentUiState = copy(
    attempt = AddPaymentAttempt.AlreadyNoted(canNoteAnother = false),
    attemptCount = attemptCount + 1,
    paymentId = null,
)

private fun AddPaymentUiState.bringingBack(payment: TakenBackPayment?): AddPaymentUiState = if (payment == null) {
    this
} else {
    copy(
        typed = Money(payment.cents).toTypedAmount(),
        method = payment.method,
        date = payment.paidAt.date,
        note = payment.note,
        takenBackTime = payment.paidAt.time,
    )
}

private fun AddPaymentUiState.changingAmount(next: TypedAmount): AddPaymentUiState = if (next.money == typed.money) {
    copy(typed = next)
} else {
    copy(typed = next, attempt = AddPaymentAttempt.None, paymentId = null)
}

private fun AddPaymentUiState.toInsert(payment: PersonPayment, paidAt: LocalDateTime): PersonPaymentInsert =
    PersonPaymentInsert(payment = payment, method = method, paidAt = paidAt, note = note)
