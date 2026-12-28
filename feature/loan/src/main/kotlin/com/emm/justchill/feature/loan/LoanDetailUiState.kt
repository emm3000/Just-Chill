package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.mvi.UiState

data class LoanDetailUiState(
    val summary: LoanSummaryUi? = null,
    val hasReadFailed: Boolean = false,
    val payments: List<LoanPaymentRowUi> = emptyList(),
    val pendingDeleteLoan: Boolean = false,
    val isDeletingLoan: Boolean = false,
    val pendingDeletePaymentId: String? = null,
    val isDeletingPayment: Boolean = false,
    val payment: LoanPaymentFormUi? = null,
) : UiState {
    val isUnreadable: Boolean get() = hasReadFailed && summary == null

    val isOutdated: Boolean get() = hasReadFailed && summary != null

    val hasPaymentRequest: Boolean get() = summary?.paymentRequest != null

    val shareablePaymentRequest: String? get() = if (isOutdated) null else summary?.paymentRequest

    val canSharePaymentRequest: Boolean get() = shareablePaymentRequest != null

    val pendingDeletePayment: LoanPaymentRowUi? get() = payments.find { it.paymentId == pendingDeletePaymentId }

    fun withPayment(change: LoanPaymentFormUi.() -> LoanPaymentFormUi): LoanDetailUiState =
        copy(payment = payment?.change())
}
