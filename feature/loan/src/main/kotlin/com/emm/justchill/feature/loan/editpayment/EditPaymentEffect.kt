package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface EditPaymentEffect : UiEffect {

    data object PaymentSaved : EditPaymentEffect

    data class PaymentDeleted(val deleted: DeletedPayment) : EditPaymentEffect

    data object NavigateBack : EditPaymentEffect
}
