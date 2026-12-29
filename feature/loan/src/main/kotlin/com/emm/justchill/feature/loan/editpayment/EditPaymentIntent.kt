package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface EditPaymentIntent : UiIntent {

    sealed interface PaymentEdit : EditPaymentIntent

    data class AmountTyped(val amount: Money) : PaymentEdit

    data class MethodPicked(val method: PaymentMethod) : PaymentEdit

    data class DayPicked(val date: LocalDate) : PaymentEdit

    data object EditsDiscarded : PaymentEdit

    sealed interface FieldTold : EditPaymentIntent

    data class NoteChanged(val note: String) : FieldTold

    data class NoteClosed(val note: String) : FieldTold

    data class SheetRequested(val sheet: EditPaymentSheet) : EditPaymentIntent

    data object SheetDismissed : EditPaymentIntent

    data object SaveClicked : EditPaymentIntent

    data object DeleteClicked : EditPaymentIntent

    data object BackClicked : EditPaymentIntent

    data object LeaveConfirmed : EditPaymentIntent

    data object RetryClicked : EditPaymentIntent
}
