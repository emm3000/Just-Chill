package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.PersonPayment
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.format.relativeDayLabel
import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private val unreadAlreadyNoted: AddPaymentAttempt = AddPaymentAttempt.AlreadyNoted(canNoteAnother = false)

data class AddPaymentUiState(
    val today: LocalDate,
    val personName: String,
    val direction: LoanDirection,
    val typed: TypedAmount = TypedAmount(),
    val method: PaymentMethod = PaymentMethod.Cash,
    val date: LocalDate? = null,
    val note: String = "",
    val typedNote: String? = null,
    val takenBackTime: LocalTime? = null,
    val owed: OwedLoans = OwedLoans.Loading,
    val attempt: AddPaymentAttempt = AddPaymentAttempt.None,
    val attemptCount: Int = 0,
    val paymentId: LoanPaymentId? = null,
    val openSheet: AddPaymentSheet? = null,
    val isOnScreen: Boolean = false,
) : UiState {

    val dateLabel: String get() = date?.let { relativeDayLabel(it, today) } ?: "Hoy"

    val pickerDate: LocalDate get() = date ?: today

    val noteBeingTyped: String get() = typedNote ?: note

    val isSaving: Boolean
        get() = when (attempt) {
            is AddPaymentAttempt.Running, is AddPaymentAttempt.Done -> true

            AddPaymentAttempt.None, AddPaymentAttempt.Failed, AddPaymentAttempt.LoansChanged,
            is AddPaymentAttempt.AlreadyNoted,
            -> false
        }

    val isWaitingUnderItsWords: Boolean
        get() = isOnScreen && attempt == unreadAlreadyNoted && openSheet == null && owed is OwedLoans.Loaded

    private val readLoans: LoansWithPerson? get() = (owed as? OwedLoans.Loaded)?.loans

    private val shownLoans: LoansWithPerson?
        get() = when (attempt) {
            is AddPaymentAttempt.Running -> attempt.shownLoans

            is AddPaymentAttempt.Done -> attempt.shownLoans

            AddPaymentAttempt.None, AddPaymentAttempt.Failed, AddPaymentAttempt.LoansChanged,
            is AddPaymentAttempt.AlreadyNoted,
            -> readLoans
        }

    val payment: PersonPayment? get() = shownLoans?.let { loans -> PersonPayment(loans, typed.money) }

    val balance: Money get() = shownLoans?.personBalance ?: Money.Zero

    val half: Money get() = Money((balance.cents + 1) / 2)

    val outlook: PaymentOutlook get() = payment.outlook()

    val savablePayment: PersonPayment?
        get() = payment?.takeIf { !isSaving && attempt != unreadAlreadyNoted && it.refusal == null }
}
