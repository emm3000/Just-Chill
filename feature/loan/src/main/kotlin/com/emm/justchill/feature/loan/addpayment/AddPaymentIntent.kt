package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.feature.loan.addpayment.AddPaymentIntent.IgnoredWhileSaving
import kotlinx.datetime.LocalDate

sealed interface AddPaymentIntent : UiIntent {

    sealed interface IgnoredWhileSaving : AddPaymentIntent

    data class OnKeyPressed(val key: KeypadKey) : IgnoredWhileSaving

    data object OnWholeBalancePicked : IgnoredWhileSaving

    data object OnHalfPicked : IgnoredWhileSaving

    data class OnMethodSelected(val value: PaymentMethod) : IgnoredWhileSaving

    data class OnDateSelected(val value: LocalDate) : IgnoredWhileSaving

    data class OnSheetRequested(val sheet: AddPaymentSheet) : IgnoredWhileSaving

    data object OnSaveClicked : IgnoredWhileSaving

    data class OnNoteChange(val value: String) : AddPaymentIntent

    data class OnNoteClosed(val value: String) : AddPaymentIntent

    data object OnSheetDismissed : AddPaymentIntent

    data object OnRetryClicked : AddPaymentIntent

    data object OnResumed : AddPaymentIntent

    data object OnPaused : AddPaymentIntent
}
