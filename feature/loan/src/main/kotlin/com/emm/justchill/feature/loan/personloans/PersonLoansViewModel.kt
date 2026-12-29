package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.loan.balancesByDirection
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.loan.FailedRead
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.onEach

class PersonLoansViewModel(
    private val personKey: String,
    personName: String,
    direction: LoanDirection,
    private val personLoansRepository: PersonLoansRepository,
    private val todayFlow: TodayFlow,
) : MviViewModel<PersonLoansUiState, PersonLoansIntent, PersonLoansEffect>(
    PersonLoansUiState(personName = personName, direction = direction, today = todayFlow.today()),
) {

    private var isShareSheetOpen: Boolean = false

    private val loansRead: RestartableRead = RestartableRead(::readLoans)

    init {
        followToday()
    }

    private fun followToday(): Job = todayFlow()
        .onEach { today -> updateState { copy(today = today) } }
        .launchSafeIn(onError = { null })

    private fun readLoans(): Job = personLoansRepository.loansInBothDirections(personKey)
        .onEach { loans ->
            updateState {
                copy(
                    personName = loans.balancesByDirection().firstOrNull()?.personName ?: personName,
                    loans = loans,
                    failedRead = null,
                ).withoutAStaleRequest()
            }
        }
        .launchSafeIn(
            onError = {
                updateState { copy(failedRead = FailedRead.Stopped).withoutAStaleRequest() }
                null
            },
        )

    private fun readAgainIfFailed() {
        if (currentState.failedRead != FailedRead.Stopped) return
        updateState { copy(failedRead = FailedRead.Retrying) }
        loansRead.restartIfStopped()
    }

    private fun openPaymentRequest() {
        updateState { copy(requestDraft = requestDraft ?: PaymentRequestDraft()).withoutAStaleRequest() }
    }

    private fun startChangingTheText() {
        updateState { copy(requestDraft = requestDraft?.copy(typedText = requestText, isBeingChanged = true)) }
    }

    private fun followTheField(text: String) {
        if (currentState.requestDraft?.isBeingChanged != true) return
        updateState { copy(requestDraft = requestDraft?.copy(typedText = text)) }
    }

    private fun copyPaymentRequest(typedText: String?) {
        val message: String = currentState.messageToSend(typedText) ?: return
        updateState { copy(requestDraft = null) }
        sendEffect(PersonLoansEffect.CopyPaymentRequest(message))
    }

    private fun sharePaymentRequest(typedText: String?) {
        val message: String = currentState.messageToSend(typedText) ?: return
        if (isShareSheetOpen) return
        isShareSheetOpen = true
        sendEffect(PersonLoansEffect.SharePaymentRequest(message))
    }

    override fun onIntent(intent: PersonLoansIntent) {
        when (intent) {
            PersonLoansIntent.ScreenShown, PersonLoansIntent.RetryClicked -> readAgainIfFailed()

            PersonLoansIntent.ScreenResumed -> isShareSheetOpen = false

            PersonLoansIntent.PaymentRequestClicked -> openPaymentRequest()

            PersonLoansIntent.PaymentRequestDismissed -> updateState { copy(requestDraft = null) }

            PersonLoansIntent.PaymentRequestChangeClicked -> startChangingTheText()

            is PersonLoansIntent.PaymentRequestTextChanged -> followTheField(intent.text)

            is PersonLoansIntent.PaymentRequestSendClicked -> sharePaymentRequest(intent.typedText)

            is PersonLoansIntent.PaymentRequestCopyClicked -> copyPaymentRequest(intent.typedText)

            PersonLoansIntent.PaymentClicked -> sendEffect(
                PersonLoansEffect.NavigateToPaymentPad(currentState.personName),
            )

            PersonLoansIntent.OtherDirectionClicked -> sendEffect(
                PersonLoansEffect.NavigateToOtherDirection(currentState.personName, currentState.direction.opposite()),
            )

            is PersonLoansIntent.RecordClicked -> sendEffect(PersonLoansEffect.OpenRecord(intent.record))
        }
    }
}

private fun LoanDirection.opposite(): LoanDirection = when (this) {
    LoanDirection.Lent -> LoanDirection.Borrowed
    LoanDirection.Borrowed -> LoanDirection.Lent
}
