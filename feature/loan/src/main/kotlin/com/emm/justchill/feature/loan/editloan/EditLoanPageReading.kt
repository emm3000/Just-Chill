package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.feature.loan.editor.EditorWrite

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
            isStale = false,
        )
    }
}

internal fun EditLoanPage.afterFailedRead(): EditLoanPage =
    this as? EditLoanPage.Editing ?: EditLoanPage.Unreadable(isRetrying = false)
