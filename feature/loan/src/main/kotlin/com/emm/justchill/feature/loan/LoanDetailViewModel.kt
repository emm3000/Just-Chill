package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.DeleteLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentInsert
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanPaymentUpdate
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.RegisterLoanPaymentUseCase
import com.emm.justchill.core.domain.loan.UpdateLoanPaymentUseCase
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.centsToMoney
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@Suppress("LongParameterList")
class LoanDetailViewModel(
    private val loanId: String,
    private val loanRepository: LoanRepository,
    private val loanPaymentRepository: LoanPaymentRepository,
    private val deleteLoan: DeleteLoanUseCase,
    private val registerLoanPayment: RegisterLoanPaymentUseCase,
    private val updateLoanPayment: UpdateLoanPaymentUseCase,
    private val todayFlow: TodayFlow,
    private val clock: Clock,
    private val zone: TimeZone,
) : MviViewModel<LoanDetailUiState, LoanDetailIntent, LoanDetailEffect>(LoanDetailUiState()) {

    private var hasExited = false
    private var isShown: Boolean = true
    private var isShareSheetOpen: Boolean = false

    private var loadedLoan: Loan? = null
    private var loadedPayments: List<LoanPayment> = emptyList()
    private var untoldReadFailure: String? = null

    private var loanRead: Job = readLoan()

    private fun readLoan(): Job = combine(
        loanRepository.byId(LoanId(loanId)),
        loanPaymentRepository.byLoan(LoanId(loanId)),
    ) { loan: Loan?, payments: List<LoanPayment> -> loan to payments }
        .onEach { (loan: Loan?, payments: List<LoanPayment>) ->
            if (loan == null) {
                exitDeletedLoan()
                return@onEach
            }
            loadedLoan = loan
            loadedPayments = payments
            val nextSummary: LoanSummaryUi = loanSummaryUi(loan, payments.totalPaid())
            updateState {
                copy(
                    summary = nextSummary,
                    hasReadFailed = false,
                    payments = payments.toUi(),
                    payment = payment?.let { form -> if (form.isSaving) form else form.withMaximum(loan, payments) },
                )
            }
        }
        .launchSafeIn(
            onError = { e: DomainException ->
                updateState { copy(hasReadFailed = true, payment = payment?.withoutMaximum()) }
                if (isShown) tellOrKeepReadFailure(e.toUserMessage()) else null
            },
        )

    private fun readAgainIfFailed() {
        if (!currentState.hasReadFailed || loanRead.isActive) return
        untoldReadFailure = null
        loanRead = readLoan()
    }

    override fun onIntent(intent: LoanDetailIntent) {
        when (intent) {
            is LoanDetailIntent.ScreenVisibilityChanged -> {
                isShown = intent.isShown
                if (isShown) readAgainIfFailed()
            }

            LoanDetailIntent.ScreenResumed -> isShareSheetOpen = false

            LoanDetailIntent.OnPaymentRequestClick -> {
                currentState.shareablePaymentRequest?.takeUnless { isShareSheetOpen }?.let { message ->
                    isShareSheetOpen = true
                    sendEffect(LoanDetailEffect.SharePaymentRequest(message))
                }
            }

            LoanDetailIntent.OnEditLoanClick -> sendEffect(LoanDetailEffect.NavigateToEditLoan)

            LoanDetailIntent.OnDeleteLoanClick -> updateState { copy(pendingDeleteLoan = true) }

            LoanDetailIntent.OnDeleteLoanDismiss -> updateState { copy(pendingDeleteLoan = false) }

            LoanDetailIntent.OnDeleteLoanConfirm -> confirmDeleteLoan()

            is LoanDetailIntent.OnDeletePaymentClick -> {
                updateState { copy(pendingDeletePaymentId = intent.paymentId) }
            }

            LoanDetailIntent.OnDeletePaymentDismiss -> updateState { copy(pendingDeletePaymentId = null) }

            LoanDetailIntent.OnDeletePaymentConfirm -> confirmDeletePayment()

            is LoanDetailIntent.PaymentFormIntent -> onPaymentFormIntent(intent)
        }
    }

    private fun onPaymentFormIntent(intent: LoanDetailIntent.PaymentFormIntent) {
        when (intent) {
            LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick -> openPaymentSheet(
                LoanPaymentFormUi(loanId = loanId, today = todayFlow.today(), remainingCents = null),
            )

            is LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick -> {
                loadedPayments.find { payment -> payment.id.value == intent.paymentId }
                    ?.let { payment -> openPaymentSheet(editPaymentForm(payment, todayFlow.today())) }
            }

            is LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange -> {
                updateState { withPayment { copy(amountDigits = intent.digits, failureMessage = null) } }
            }

            is LoanDetailIntent.PaymentFormIntent.OnPaymentMethodChange -> {
                updateState { withPayment { copy(method = intent.method, failureMessage = null) } }
            }

            is LoanDetailIntent.PaymentFormIntent.OnPaymentDateSelected -> {
                updateState { withPayment { copy(date = intent.value, failureMessage = null) } }
            }

            is LoanDetailIntent.PaymentFormIntent.OnPaymentNoteChange -> {
                updateState { withPayment { copy(note = intent.value, failureMessage = null) } }
            }

            is LoanDetailIntent.PaymentFormIntent.OnPaymentSheetRequested -> {
                updateState { withPayment { copy(openSheet = intent.sheet) } }
            }

            LoanDetailIntent.PaymentFormIntent.OnPaymentSheetDismissed -> {
                updateState { withPayment { copy(openSheet = null) } }
            }

            LoanDetailIntent.PaymentFormIntent.OnPaymentDismiss -> closePaymentSheet()

            LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm -> confirmPayment()
        }
    }

    private fun tellOrKeepReadFailure(message: String): LoanDetailEffect? {
        if (currentState.payment == null) return LoanDetailEffect.ShowReadError(message)
        untoldReadFailure = message
        return null
    }

    private fun openPaymentSheet(form: LoanPaymentFormUi) {
        val loan: Loan? = loadedLoan
        updateState {
            copy(payment = if (loan == null || hasReadFailed) form else form.withMaximum(loan, loadedPayments))
        }
    }

    private fun closePaymentSheet() {
        updateState { copy(payment = null) }
        val message: String = untoldReadFailure ?: return
        untoldReadFailure = null
        sendEffect(LoanDetailEffect.ShowReadError(message))
    }

    private fun confirmDeleteLoan() = launchSafe(
        onError = { e ->
            updateState { copy(isDeletingLoan = false, pendingDeleteLoan = false) }
            LoanDetailEffect.ShowError(e.toUserMessage())
        },
    ) {
        if (currentState.isDeletingLoan) return@launchSafe
        updateState { copy(isDeletingLoan = true) }
        deleteLoan(LoanId(loanId))
        exitDeletedLoan()
    }

    private fun exitDeletedLoan() {
        if (hasExited) return
        hasExited = true
        sendEffect(LoanDetailEffect.LoanDeleted)
    }

    private fun confirmDeletePayment() = launchSafe(
        onError = { e ->
            updateState { copy(isDeletingPayment = false, pendingDeletePaymentId = null) }
            LoanDetailEffect.ShowError(e.toUserMessage())
        },
    ) {
        if (currentState.isDeletingPayment) return@launchSafe
        val target = currentState.pendingDeletePaymentId ?: return@launchSafe
        updateState { copy(isDeletingPayment = true) }
        loanPaymentRepository.delete(LoanPaymentId(target))
        updateState { copy(pendingDeletePaymentId = null, isDeletingPayment = false) }
        readAgainIfFailed()
    }

    private fun confirmPayment() = launchSafe(
        onError = { e ->
            val message: String = e.toUserMessage()
            val isSheetOpen: Boolean = currentState.payment != null
            updateState { withPayment { withFailure(message) } }
            if (isSheetOpen) null else LoanDetailEffect.ShowError(message)
        },
    ) {
        val form = currentState.payment ?: return@launchSafe
        if (form.isSaving) return@launchSafe
        updateState { copy(payment = payment?.copy(isSaving = true, failureMessage = null)) }
        val editingId = form.editingPaymentId
        if (editingId == null) {
            val timeOfDay = clock.now().toLocalDateTime(zone).time
            registerLoanPayment(
                LoanPaymentInsert(
                    loanId = LoanId(form.loanId),
                    amount = centsToMoney(form.amountDigits),
                    method = form.method,
                    paidAt = LocalDateTime(form.date ?: form.today, timeOfDay),
                    note = form.note,
                ),
            )
        } else {
            val timeOfDay = form.originalPaidAt?.time ?: clock.now().toLocalDateTime(zone).time
            updateLoanPayment(
                LoanPaymentUpdate(
                    id = LoanPaymentId(editingId),
                    amount = centsToMoney(form.amountDigits),
                    method = form.method,
                    paidAt = LocalDateTime(form.date ?: form.today, timeOfDay),
                    note = form.note,
                ),
            )
        }
        readAgainIfFailed()
        closePaymentSheet()
    }
}
