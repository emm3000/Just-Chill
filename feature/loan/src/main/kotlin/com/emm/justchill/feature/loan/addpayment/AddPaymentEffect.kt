package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface AddPaymentEffect : UiEffect {

    data class PaymentSaved(val payment: SavedPayment) : AddPaymentEffect
}
