package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.remaining
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.date.DateShortcut
import com.emm.justchill.core.presentation.date.dateShortcutsOf
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.isSavableAmount
import com.emm.justchill.core.presentation.format.moneyCentsString
import com.emm.justchill.core.presentation.format.relativeDayLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

data class LoanPaymentFormUi(
    val loanId: String,
    val today: LocalDate,
    val remainingCents: Long?,
    val amountDigits: String = "",
    val method: PaymentMethod = PaymentMethod.Cash,
    val date: LocalDate? = null,
    val note: String = "",
    val isSaving: Boolean = false,
    val editingPaymentId: String? = null,
    val originalPaidAt: LocalDateTime? = null,
    val maxAmountLabel: String? = null,
    val openSheet: PaymentSheet? = null,
    val failureMessage: String? = null,
    val failureCount: Int = 0,
) {
    val pickerDate: LocalDate get() = date ?: today

    val methodOptions: List<PaymentMethodOptionUi>
        get() = PaymentMethod.entries.map { PaymentMethodOptionUi(it, it.label, it == method) }

    val dateLabel: String get() = relativeDayLabel(pickerDate, today)

    val dateShortcuts: List<DateShortcut> get() = dateShortcutsOf(today)

    val isSaveEnabled: Boolean get() = amountDigits.isSavableAmount() && !exceedsRemaining

    val amountError: String?
        get() = if (exceedsRemaining) ValidationCode.PaymentExceedsBalance.toUserMessage() else null

    fun withFailure(message: String): LoanPaymentFormUi =
        copy(isSaving = false, failureMessage = message, failureCount = failureCount + 1)

    fun withoutMaximum(): LoanPaymentFormUi = copy(remainingCents = null, maxAmountLabel = null)

    private val exceedsRemaining: Boolean
        get() = remainingCents != null && amountDigits.isSavableAmount() && amountCents > remainingCents

    private val amountCents: Long get() = amountDigits.toLongOrNull() ?: 0L
}

internal fun LoanPaymentFormUi.withMaximum(loan: Loan, payments: List<LoanPayment>): LoanPaymentFormUi {
    val edited: LoanPayment? = payments.find { payment -> payment.id.value == editingPaymentId }
    val paidByOthers: Money = payments.totalPaid() - (edited?.amount ?: Money.Zero)
    val maximum: Money = remaining(loan.totalDue, paidByOthers)
    return copy(remainingCents = maximum.cents, maxAmountLabel = formatNeutral(maximum.format()))
}

internal fun editPaymentForm(payment: LoanPayment, today: LocalDate): LoanPaymentFormUi = LoanPaymentFormUi(
    loanId = payment.loanId.value,
    today = today,
    remainingCents = null,
    amountDigits = moneyCentsString(payment.amount),
    method = payment.method,
    date = payment.paidAt.date,
    note = payment.note,
    editingPaymentId = payment.id.value,
    originalPaidAt = payment.paidAt,
)
