package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.feature.loan.editor.EditorWrite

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
            isStale = false,
        )
    }
}

internal fun EditPaymentPage.afterFailedRead(): EditPaymentPage =
    this as? EditPaymentPage.Editing ?: EditPaymentPage.Unreadable(isRetrying = false)
