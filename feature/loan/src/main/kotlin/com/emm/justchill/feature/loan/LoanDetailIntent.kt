package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface LoanDetailIntent : UiIntent {
    data class ScreenVisibilityChanged(val isShown: Boolean) : LoanDetailIntent
    data object ScreenResumed : LoanDetailIntent

    data object OnPaymentRequestClick : LoanDetailIntent

    data object OnEditLoanClick : LoanDetailIntent

    data object OnDeleteLoanClick : LoanDetailIntent
    data object OnDeleteLoanConfirm : LoanDetailIntent
    data object OnDeleteLoanDismiss : LoanDetailIntent

    data class OnDeletePaymentClick(val paymentId: String) : LoanDetailIntent
    data object OnDeletePaymentConfirm : LoanDetailIntent
    data object OnDeletePaymentDismiss : LoanDetailIntent

    sealed interface PaymentFormIntent : LoanDetailIntent {
        data object OnAddPaymentClick : PaymentFormIntent
        data class OnEditPaymentClick(val paymentId: String) : PaymentFormIntent
        data class OnPaymentAmountChange(val digits: String) : PaymentFormIntent
        data class OnPaymentMethodChange(val method: PaymentMethod) : PaymentFormIntent
        data class OnPaymentDateSelected(val value: LocalDate) : PaymentFormIntent
        data class OnPaymentNoteChange(val value: String) : PaymentFormIntent
        data class OnPaymentSheetRequested(val sheet: PaymentSheet) : PaymentFormIntent
        data object OnPaymentSheetDismissed : PaymentFormIntent
        data object OnPaymentConfirm : PaymentFormIntent
        data object OnPaymentDismiss : PaymentFormIntent
    }
}
