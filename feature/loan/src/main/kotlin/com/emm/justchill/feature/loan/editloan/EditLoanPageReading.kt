package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.presentation.editor.EditorWrite

internal fun EditLoanPage.afterReading(read: ReadLoan): EditLoanPage {
    val editing: EditLoanPage.Editing? = this as? EditLoanPage.Editing
    val isDeleting: Boolean = editing?.writing?.isRunning(EditorWrite.Delete) == true
    return when {
        read.stored == null -> if (isDeleting) this else EditLoanPage.Gone

        editing == null -> EditLoanPage.Editing(read.stored, read.payments, read.balances)

        else -> editing.copy(
            stored = read.stored,
            payments = read.payments,
            balances = read.balances,
            interestRewriteCount = editing.rewritesOfInterestAfter(read.stored),
            noteRewriteCount = editing.rewritesOfNoteAfter(read.stored),
            isStale = false,
        )
    }
}

private fun EditLoanPage.Editing.rewritesOfInterestAfter(read: Loan): Int {
    val isRewritten: Boolean = edits.interest == null && read.interestBps != stored.interestBps
    return if (isRewritten) interestRewriteCount + 1 else interestRewriteCount
}

private fun EditLoanPage.Editing.rewritesOfNoteAfter(read: Loan): Int {
    val isRewritten: Boolean = typedNote == null && edits.note == null && read.note != stored.note
    return if (isRewritten) noteRewriteCount + 1 else noteRewriteCount
}

internal fun EditLoanPage.afterFailedRead(): EditLoanPage =
    this as? EditLoanPage.Editing ?: EditLoanPage.Unreadable(isRetrying = false)
