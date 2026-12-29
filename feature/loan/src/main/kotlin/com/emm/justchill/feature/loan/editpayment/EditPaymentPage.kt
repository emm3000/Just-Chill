package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentUpdate
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.editor.EditorWriting
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

sealed interface EditPaymentPage {

    data object Loading : EditPaymentPage

    data class Unreadable(val isRetrying: Boolean) : EditPaymentPage

    data object Gone : EditPaymentPage

    data class Editing(
        val stored: LoanPayment,
        val loan: Loan,
        val paidByTheOthers: Money,
        val edits: PaymentEdits = PaymentEdits(),
        val typedNote: String? = null,
        val noteRewriteCount: Int = 0,
        val sheet: EditPaymentSheet? = null,
        val writing: EditorWriting<LoanOrPaymentWriteFailure> = EditorWriting(),
        val isStale: Boolean = false,
    ) : EditPaymentPage {

        val amount: Money get() = edits.amount ?: stored.amount

        val method: PaymentMethod get() = edits.method ?: stored.method

        val date: LocalDate get() = edits.date ?: stored.paidAt.date

        val note: String get() = edits.note ?: stored.note

        val noteBeingTyped: String get() = typedNote ?: note

        val mostThatFits: Money get() = Money((loan.totalDue - paidByTheOthers).cents.coerceAtLeast(0L))

        val edited: LoanPaymentUpdate
            get() = LoanPaymentUpdate(
                amount = amount,
                method = method,
                paidAt = LocalDateTime(date, stored.paidAt.time),
                note = note,
            )

        val hasChanges: Boolean get() = edited != stored.unchanged()

        val isShowingChanges: Boolean get() = hasChanges || writing.isRunning(EditorWrite.Save)

        val isTooMuch: Boolean get() = hasChanges && !writing.isRunning && amount.cents > mostThatFits.cents

        val canSave: Boolean get() = hasChanges && !isTooMuch && !writing.isRunning

        val isAskingToLeave: Boolean get() = sheet == EditPaymentSheet.LeaveUnsaved
    }
}

private fun LoanPayment.unchanged(): LoanPaymentUpdate =
    LoanPaymentUpdate(amount = amount, method = method, paidAt = paidAt, note = note)
