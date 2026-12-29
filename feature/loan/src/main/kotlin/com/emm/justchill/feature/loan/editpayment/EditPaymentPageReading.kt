package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.presentation.editor.EditorWrite

internal fun EditPaymentPage.afterReading(read: ReadPayment?): EditPaymentPage {
    val editing: EditPaymentPage.Editing? = this as? EditPaymentPage.Editing
    val isDeleting: Boolean = editing?.writing?.isRunning(EditorWrite.Delete) == true
    return when {
        read == null -> if (isDeleting) this else EditPaymentPage.Gone

        editing == null -> EditPaymentPage.Editing(read.stored, read.loan, read.paidByTheOthers)

        else -> editing.copy(
            stored = read.stored,
            loan = read.loan,
            paidByTheOthers = read.paidByTheOthers,
            noteRewriteCount = editing.rewritesOfNoteAfter(read.stored),
            isStale = false,
        )
    }
}

private fun EditPaymentPage.Editing.rewritesOfNoteAfter(read: LoanPayment): Int {
    val isRewritten: Boolean = typedNote == null && edits.note == null && read.note != stored.note
    return if (isRewritten) noteRewriteCount + 1 else noteRewriteCount
}

internal fun EditPaymentPage.afterFailedRead(): EditPaymentPage =
    this as? EditPaymentPage.Editing ?: EditPaymentPage.Unreadable(isRetrying = false)
