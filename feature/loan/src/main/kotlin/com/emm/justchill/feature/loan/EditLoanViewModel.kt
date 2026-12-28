package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanUpdate
import com.emm.justchill.core.domain.loan.UpdateLoanUseCase
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.centsToMoney
import com.emm.justchill.core.presentation.format.isSavableAmount
import com.emm.justchill.core.presentation.format.moneyCentsString
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@Suppress("LongParameterList")
class EditLoanViewModel(
    private val loanId: String,
    private val loanRepository: LoanRepository,
    private val updateLoan: UpdateLoanUseCase,
    private val todayFlow: TodayFlow,
    private val clock: Clock,
    private val zone: TimeZone,
) : MviViewModel<EditLoanUiState, EditLoanIntent, EditLoanEffect>(
    EditLoanUiState(today = todayFlow.today()),
) {

    private var loadedLentAt: LocalDateTime? = null

    private var allPersonNames: List<String> = emptyList()

    init {
        loanRepository.balancesByPerson()
            .onEach { balances ->
                allPersonNames = balances.map { it.personName }.distinct().sorted()
                updateState { copy(personSuggestions = filterPersonSuggestions(personName)) }
            }
            .launchSafeIn(onError = { e -> EditLoanEffect.ShowError(e.toUserMessage()) })

        launchSafe(onError = { e -> EditLoanEffect.ShowError(e.toUserMessage()) }) { loadLoan() }
    }

    override fun onIntent(intent: EditLoanIntent) {
        updateState { copy(today = todayFlow.today()) }
        when (intent) {
            is EditLoanIntent.OnPersonNameChange -> {
                updateState {
                    copy(
                        personName = intent.value,
                        personSuggestions = filterPersonSuggestions(intent.value),
                    ).recalcSaveEnabled()
                }
            }

            is EditLoanIntent.OnAmountChange -> {
                updateState { copy(amountDigits = intent.digits, amountError = null).recalcSaveEnabled() }
            }

            is EditLoanIntent.OnInterestPercentChange -> {
                updateState {
                    copy(
                        interestPercentText = sanitizeInterestPercentInput(intent.value),
                        interestError = null,
                        amountError = null,
                    )
                }
            }

            is EditLoanIntent.OnDateSelected -> updateState { copy(date = intent.value) }

            is EditLoanIntent.OnNoteChange -> updateState { copy(note = intent.value) }

            EditLoanIntent.Save -> save()

            is EditLoanIntent.OnSheetRequested -> updateState { copy(openSheet = intent.sheet) }

            EditLoanIntent.OnSheetDismissed -> updateState { copy(openSheet = null) }
        }
    }

    private suspend fun loadLoan() {
        val loan: Loan? = loanRepository.byId(LoanId(loanId)).first()
        if (loan == null) {
            sendEffect(EditLoanEffect.NavigateBack)
            return
        }
        loadedLentAt = loan.lentAt
        updateState {
            copy(
                personName = loan.personName,
                personSuggestions = filterPersonSuggestions(loan.personName),
                amountDigits = moneyCentsString(loan.principal),
                interestPercentText = bpsToPercentText(loan.interestBps),
                date = loan.lentAt.date,
                note = loan.note,
            ).recalcSaveEnabled()
        }
    }

    private fun filterPersonSuggestions(personName: String): List<String> =
        allPersonNames.filter { it.contains(personName, ignoreCase = true) && it != personName }

    private fun save() = launchSafe(onError = ::refuse) {
        if (currentState.isSaving) return@launchSafe
        updateState { copy(isSaving = true) }
        val form: EditLoanUiState = currentState
        val timeOfDay: LocalTime = clock.now().toLocalDateTime(zone).time
        val lentAt = LocalDateTime(form.date ?: todayFlow.today(), loadedLentAt?.time ?: timeOfDay)
        updateLoan(
            LoanId(loanId),
            LoanUpdate(
                personName = form.personName,
                principal = centsToMoney(form.amountDigits),
                interestBps = percentTextToBps(form.interestPercentText),
                note = form.note,
                lentAt = lentAt,
            ),
        )
        sendEffect(EditLoanEffect.NavigateBack)
    }

    private fun refuse(error: DomainException): EditLoanEffect? {
        val code: ValidationCode = (error as? DomainException.ValidationError)?.code ?: ValidationCode.Unspecified
        val message: String = error.toUserMessage()
        updateState { copy(isSaving = false) }
        return when (code) {
            ValidationCode.InterestOutOfRange -> {
                updateState { copy(interestError = message) }
                null
            }

            ValidationCode.TotalBelowPaid -> {
                updateState { copy(amountError = message) }
                null
            }

            else -> EditLoanEffect.ShowError(message)
        }
    }
}

private fun EditLoanUiState.recalcSaveEnabled(): EditLoanUiState =
    copy(isSaveEnabled = personName.isNotBlank() && amountDigits.isSavableAmount())
