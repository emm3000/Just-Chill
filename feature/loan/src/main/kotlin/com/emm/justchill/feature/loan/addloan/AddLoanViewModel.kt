package com.emm.justchill.feature.loan.addloan

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.namesTheReader
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.amount.onceAlreadyNotedIsRead
import com.emm.justchill.core.presentation.amount.toTypedAmount
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.loan.TakenBackLoan
import com.emm.justchill.feature.loan.addloan.AddLoanIntent.IgnoredWhileSaving
import com.emm.justchill.feature.loan.personchooser.spellingOf
import com.emm.justchill.feature.loan.typedInterestOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val PEOPLE_UNREAD: String = "could not read the people with debts; the pad opens without offering them"

class AddLoanViewModel(
    takenBack: TakenBackLoan?,
    private val createLoan: CreateLoanUseCase,
    private val uniqueIdProvider: UniqueIdProvider,
    private val personBalanceRepository: PersonBalanceRepository,
    private val loanUndoRepository: LoanUndoRepository,
    private val todayFlow: TodayFlow,
    private val clock: Clock,
    private val zone: TimeZone,
    private val savedState: SavedStateHandle,
    private val logger: DiagnosticsLogger,
) : MviViewModel<AddLoanUiState, AddLoanIntent, AddLoanEffect>(
    AddLoanUiState(today = todayFlow.today()).bringingBack(takenBack).withDraftIn(savedState),
) {

    private val peopleRead: RestartableRead = RestartableRead(::readPeople)

    init {
        state.onEach(savedState::keepDraftOf).launchSafeIn(onError = { null })
        todayFlow()
            .onEach { today: LocalDate -> updateState { copy(today = today) } }
            .launchSafeIn(onError = { null })
        state.map { it.isWaitingUnderItsWords }
            .onceAlreadyNotedIsRead(::offerAnother)
            .launchSafeIn(onError = { null })
    }

    override fun onIntent(intent: AddLoanIntent) {
        updateState { copy(today = todayFlow.today()) }
        when (intent) {
            is IgnoredWhileSaving -> if (!currentState.isSaving) onDraftIntent(intent)
            is AddLoanIntent.OnInterestChange -> updateState { charging { typed(intent.value) } }
            is AddLoanIntent.OnInterestRefused -> updateState { charging { refusing(intent.value) } }
            is AddLoanIntent.OnInterestClosed -> updateState { closingTheInterest(intent.value) }
            is AddLoanIntent.OnOtherPersonNameChange -> updateState { naming(intent.value) }
            is AddLoanIntent.OnNoteChange -> updateState { typingNote(intent.value) }
            is AddLoanIntent.OnNoteClosed -> updateState { closingNote(intent.value) }
            AddLoanIntent.OnSheetDismissed -> updateState { copy(openSheet = null) }
            AddLoanIntent.OnRetryClicked -> retryReading()
            AddLoanIntent.OnResumed -> comeOnScreen()
            AddLoanIntent.OnPaused -> updateState { copy(isOnScreen = false) }
        }
    }

    private fun onDraftIntent(intent: IgnoredWhileSaving) {
        when (intent) {
            is AddLoanIntent.OnKeyPressed -> updateState { typing(intent.key) }
            is AddLoanIntent.OnDirectionChange -> updateState { copy(direction = intent.value) }
            is AddLoanIntent.OnDateSelected -> updateState { copy(date = intent.value) }
            is AddLoanIntent.OnPersonPicked -> save(intent.name)
            is AddLoanIntent.OnOtherPersonConfirmed -> saveWithTheOtherPerson(intent.name)
            is AddLoanIntent.OnSheetRequested -> updateState { opening(intent.sheet) }
        }
    }

    private fun readPeople(): Job = personBalanceRepository.balancesInBothDirections()
        .onEach { balances -> updateState { copy(knownPeople = KnownPeople.Loaded(balances)) } }
        .launchSafeIn(
            onError = { error: DomainException ->
                logger.warn(PEOPLE_UNREAD, error)
                updateState {
                    copy(knownPeople = knownPeople as? KnownPeople.Loaded ?: KnownPeople.Unread(isRetrying = false))
                }
                null
            },
        )

    private fun retryReading() {
        if (currentState.knownPeople != KnownPeople.Unread(isRetrying = false)) return
        updateState { copy(knownPeople = KnownPeople.Unread(isRetrying = true)) }
        peopleRead.restartIfStopped()
    }

    private fun saveWithTheOtherPerson(name: String) {
        if (currentState.openSheet != AddLoanSheet.OtherPerson) return
        updateState { naming(name) }
        if (name.isBlank()) return
        save(currentState.people.spellingOf(name))
    }

    private fun save(personName: String) {
        when {
            currentState.isAskedForAnotherTooSoon -> Unit
            !currentState.hasAmount -> updateState { refusedAs(AddLoanAttempt.AmountMissing) }
            namesTheReader(personName) -> updateState { refusedAs(AddLoanAttempt.NamedTheReader) }
            else -> startWriting(personName)
        }
    }

    private fun startWriting(personName: String) {
        val loanId: LoanId = currentState.loanId ?: LoanId(uniqueIdProvider.id)
        updateState { copy(loanId = loanId, attempt = AddLoanAttempt.Running, attemptCount = attemptCount + 1) }
        write(loanId, currentState.toInsert(personName, lentAt = chosenMoment()))
    }

    private fun chosenMoment(): LocalDateTime {
        val timeOfDay: LocalTime = currentState.takenBack?.time ?: clock.now().toLocalDateTime(zone).time
        return LocalDateTime(currentState.pickerDate, timeOfDay)
    }

    private fun write(loanId: LoanId, debt: LoanInsert) {
        launchSafe(
            onError = { error: DomainException ->
                updateState { refusedWith(error) }
                null
            },
        ) {
            val written: Loan = createLoan(loanId, debt)
            val saved = SavedLoan(
                direction = written.direction,
                amount = written.principal,
                personName = written.personName,
                undoable = written,
            )
            updateState { copy(attempt = AddLoanAttempt.Done(saved)) }
            sendEffect(saved.toEffect(loanUndoRepository))
        }
    }

    private fun offerAnother() {
        updateState {
            if (!isWaitingUnderItsWords) return@updateState this
            copy(attempt = AddLoanAttempt.AlreadyNoted(canNoteAnother = true))
        }
    }

    private fun comeOnScreen() {
        updateState { copy(isOnScreen = true) }
        val done: AddLoanAttempt.Done = currentState.attempt as? AddLoanAttempt.Done ?: return
        sendEffect(done.loan.toEffect(loanUndoRepository))
    }
}

private fun SavedLoan.toEffect(undoRepository: LoanUndoRepository): AddLoanEffect.LoanSaved {
    val undo: Undo? = undoable?.let { written: Loan -> Undo { undoRepository.undoSave(written) } }
    return AddLoanEffect.LoanSaved(loan = this, undo = undo)
}

private fun AddLoanUiState.bringingBack(loan: TakenBackLoan?): AddLoanUiState = if (loan == null) {
    this
} else {
    copy(
        direction = loan.direction,
        typed = Money(loan.cents).toTypedAmount(),
        date = loan.lentAt.date,
        note = loan.note,
        interest = typedInterestOf(loan.interestBps),
        takenBack = TakenBackPersonAndHour(personName = loan.personName, time = loan.lentAt.time),
    )
}

private fun AddLoanUiState.typing(key: KeypadKey): AddLoanUiState {
    val next: TypedAmount = typed.after(key)
    val isAnswered: Boolean = when (attempt) {
        AddLoanAttempt.AmountMissing -> next.money != Money.Zero

        is AddLoanAttempt.AlreadyNoted -> next.money != typed.money

        AddLoanAttempt.None, AddLoanAttempt.NamedTheReader, AddLoanAttempt.Running, AddLoanAttempt.Failed,
        is AddLoanAttempt.Done,
        -> false
    }
    return copy(
        typed = next,
        attempt = if (isAnswered) AddLoanAttempt.None else attempt,
        loanId = loanId.takeIf { next.money == typed.money },
    )
}

private fun AddLoanUiState.refusedWith(error: DomainException): AddLoanUiState {
    val isAlreadyNoted: Boolean =
        error is DomainException.ValidationError && error.code == ValidationCode.LoanAlreadyNoted
    return if (isAlreadyNoted) {
        copy(attempt = AddLoanAttempt.AlreadyNoted(canNoteAnother = false), loanId = null)
    } else {
        copy(attempt = AddLoanAttempt.Failed)
    }
}

private fun AddLoanUiState.refusedAs(attempt: AddLoanAttempt): AddLoanUiState =
    copy(attempt = attempt, attemptCount = attemptCount + 1)

private fun AddLoanUiState.opening(sheet: AddLoanSheet): AddLoanUiState =
    if (sheet == AddLoanSheet.OtherPerson && !hasAmount) {
        refusedAs(AddLoanAttempt.AmountMissing)
    } else {
        copy(
            attempt = when (attempt) {
                AddLoanAttempt.Failed, AddLoanAttempt.NamedTheReader -> AddLoanAttempt.None

                AddLoanAttempt.None, AddLoanAttempt.AmountMissing, AddLoanAttempt.Running,
                is AddLoanAttempt.AlreadyNoted, is AddLoanAttempt.Done,
                -> attempt
            },
            openSheet = sheet,
            interest = interest.copy(isLastEditRefused = false),
        )
    }

private fun AddLoanUiState.toInsert(personName: String, lentAt: LocalDateTime): LoanInsert = LoanInsert(
    direction = direction,
    personName = personName,
    principal = typed.money,
    interestBps = interest.bps,
    note = note,
    lentAt = lentAt,
)
