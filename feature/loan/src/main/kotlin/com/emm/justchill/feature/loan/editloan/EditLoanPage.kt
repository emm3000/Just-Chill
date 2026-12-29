package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanUpdate
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.loan.totalDue
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.editor.EditorWriting
import com.emm.justchill.feature.loan.TypedInterest
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import com.emm.justchill.feature.loan.personchooser.namesWithTheirsFirst
import com.emm.justchill.feature.loan.totalPaid
import com.emm.justchill.feature.loan.typedInterestOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

sealed interface EditLoanPage {

    data object Loading : EditLoanPage

    data class Unreadable(val isRetrying: Boolean) : EditLoanPage

    data object Gone : EditLoanPage

    data class Editing(
        val stored: Loan,
        val payments: List<LoanPayment>,
        val balances: List<DirectedPersonBalance>,
        val edits: LoanEdits = LoanEdits(),
        val typedNote: String? = null,
        val noteRewriteCount: Int = 0,
        val otherPersonName: String = "",
        val readerRefusals: Int = 0,
        val interestRewriteCount: Int = 0,
        val sheet: EditLoanSheet? = null,
        val writing: EditorWriting<LoanOrPaymentWriteFailure> = EditorWriting(),
        val isStale: Boolean = false,
    ) : EditLoanPage {

        val amount: Money get() = edits.amount ?: stored.principal

        val personName: String get() = edits.personName ?: stored.personName

        val date: LocalDate get() = edits.date ?: stored.lentAt.date

        val note: String get() = edits.note ?: stored.note

        val noteBeingTyped: String get() = typedNote ?: note

        val interest: TypedInterest get() = edits.interest ?: typedInterestOf(stored.interestBps)

        val paid: Money get() = payments.totalPaid()

        val people: List<String>
            get() {
                val known: List<String> = balances.namesWithTheirsFirst(stored.direction)
                return (listOf(stored.personName) + known + personName).distinctBy(::personKey)
            }

        val edited: LoanUpdate
            get() = LoanUpdate(
                personName = personName,
                principal = amount,
                interestBps = interest.bps,
                note = note,
                lentAt = LocalDateTime(date, stored.lentAt.time),
            )

        val hasChanges: Boolean get() = edited != stored.unchanged()

        val isShowingChanges: Boolean get() = hasChanges || writing.isRunning(EditorWrite.Save)

        val isBelowPaid: Boolean
            get() = hasChanges && !writing.isRunning && totalDue(amount, interest.bps).cents < paid.cents

        val canSave: Boolean get() = hasChanges && !isBelowPaid && !writing.isRunning

        val isAskingToLeave: Boolean get() = sheet == EditLoanSheet.LeaveUnsaved
    }
}

private fun Loan.unchanged(): LoanUpdate = LoanUpdate(
    personName = personName,
    principal = principal,
    interestBps = interestBps,
    note = note,
    lentAt = lentAt,
)
