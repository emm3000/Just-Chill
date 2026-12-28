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
import com.emm.justchill.core.domain.loan.remaining
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.centsToMoney
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.moneyCentsString
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@Suppress("LongParameterList")
class LoanDetailViewModel(
    private val loanId: String,
    loanRepository: LoanRepository,
    private val loanPaymentRepository: LoanPaymentRepository,
    private val deleteLoan: DeleteLoanUseCase,
    private val registerLoanPayment: RegisterLoanPaymentUseCase,
    private val updateLoanPayment: UpdateLoanPaymentUseCase,
    private val todayFlow: TodayFlow,
    private val clock: Clock,
    private val zone: TimeZone,
) : MviViewModel<LoanDetailUiState, LoanDetailIntent, LoanDetailEffect>(LoanDetailUiState()) {

    private var hasExited = false

    private var loadedLoan: Loan? = null
    private var loadedPayments: List<LoanPayment> = emptyList()
    private var untoldReadFailure: String? = null

    init {
        combine(
            loanRepository.byId(LoanId(loanId)),
            loanPaymentRepository.byLoan(LoanId(loanId)),
        ) { loan, payments -> loan to payments }
            .onEach { (loan, payments) ->
                if (loan == null) {
                    exitDeletedLoan()
                    return@onEach
                }
                loadedLoan = loan
                loadedPayments = payments
                val paidSoFar = payments.fold(Money.Zero) { acc, payment -> acc + payment.amount }
                val nextSummary = loanSummaryUi(loan, paidSoFar)
                updateState {
                    copy(
                        summary = nextSummary,
                        payments = payments.toUi(),
                        payment = payment?.let { form -> if (form.isSaving) form else form.withCap() },
                    )
                }
            }
            .launchSafeIn(
                onError = { e ->
                    updateState { copy(hasReadFailed = true) }
                    tellReadFailureOnThePage(e.toUserMessage())
                },
            )
    }

    private fun LoanPaymentFormUi.withCap(): LoanPaymentFormUi {
        val loan = loadedLoan ?: return this
        val edited = editingPaymentId?.let { id -> loadedPayments.find { it.id.value == id } }
        val paidSoFar = loadedPayments.fold(Money.Zero) { acc, payment -> acc + payment.amount }
        val ceiling = remaining(loan.totalDue, paidSoFar - (edited?.amount ?: Money.Zero))
        return copy(remainingCents = ceiling.cents, maxAmountLabel = formatNeutral(ceiling.format()))
    }

    override fun onIntent(intent: LoanDetailIntent) {
        when (intent) {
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
            LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick -> updateState {
                val form = LoanPaymentFormUi(loanId = loanId, today = todayFlow.today(), remainingCents = 0L)
                copy(payment = form.withCap())
            }

            is LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick -> onEditPaymentClick(intent.paymentId)

            is LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange -> {
                updatePayment { copy(amountDigits = intent.digits, failureMessage = null) }
            }

            is LoanDetailIntent.PaymentFormIntent.OnPaymentMethodChange -> {
                updatePayment { copy(method = intent.method, failureMessage = null) }
            }

            is LoanDetailIntent.PaymentFormIntent.OnPaymentDateSelected -> {
                updatePayment { copy(date = intent.value, failureMessage = null) }
            }

            is LoanDetailIntent.PaymentFormIntent.OnPaymentNoteChange -> {
                updatePayment { copy(note = intent.value, failureMessage = null) }
            }

            is LoanDetailIntent.PaymentFormIntent.OnPaymentSheetRequested -> {
                updatePayment { copy(openSheet = intent.sheet) }
            }

            LoanDetailIntent.PaymentFormIntent.OnPaymentSheetDismissed -> updatePayment { copy(openSheet = null) }

            LoanDetailIntent.PaymentFormIntent.OnPaymentDismiss -> closePaymentSheet()

            LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm -> confirmPayment()
        }
    }

    private fun updatePayment(reducer: LoanPaymentFormUi.() -> LoanPaymentFormUi) {
        updateState { copy(payment = payment?.reducer()) }
    }

    private fun tellReadFailureOnThePage(message: String): LoanDetailEffect? {
        if (currentState.payment == null) return LoanDetailEffect.ShowError(message)
        untoldReadFailure = message
        return null
    }

    private fun closePaymentSheet() {
        updateState { copy(payment = null) }
        val message: String = untoldReadFailure ?: return
        untoldReadFailure = null
        sendEffect(LoanDetailEffect.ShowError(message))
    }

    private fun onEditPaymentClick(paymentId: String) {
        val payment = loadedPayments.find { it.id.value == paymentId } ?: return
        updateState {
            copy(
                payment = LoanPaymentFormUi(
                    loanId = loanId,
                    today = todayFlow.today(),
                    remainingCents = 0L,
                    amountDigits = moneyCentsString(payment.amount),
                    method = payment.method,
                    date = payment.paidAt.date,
                    note = payment.note,
                    editingPaymentId = payment.id.value,
                    originalPaidAt = payment.paidAt,
                ).withCap(),
            )
        }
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
    }

    private fun confirmPayment() = launchSafe(
        onError = { e ->
            val message: String = e.toUserMessage()
            val isSheetOpen: Boolean = currentState.payment != null
            updatePayment { withFailure(message) }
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
        closePaymentSheet()
    }
}
