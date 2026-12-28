package com.emm.justchill.feature.loan.addpayment

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.loan.PadLine

@Composable
internal fun PaymentAttemptLine(state: AddPaymentUiState, modifier: Modifier = Modifier) {
    val text: String? = state.attemptText

    PadLine(
        text = text,
        ink = LocalEmmColors.current.attemptInk(state.attempt),
        isAnnounced = true,
        announcementCount = state.attemptCount,
        modifier = modifier,
    )
}

private val AddPaymentUiState.attemptText: String?
    get() = when (attempt) {
        AddPaymentAttempt.None -> if (takenBackTime == null) null else "Ya no está guardado"
        AddPaymentAttempt.Failed -> "No se guardó. Prueba otra vez"
        AddPaymentAttempt.LoansChanged -> "Las deudas cambiaron. Mira a dónde va"
        is AddPaymentAttempt.AlreadyNoted -> "Ya lo habías anotado. ¿Es otro pago?"
        is AddPaymentAttempt.Running, is AddPaymentAttempt.Done -> null
    }

private fun EmmColors.attemptInk(attempt: AddPaymentAttempt): Color = when (attempt) {
    AddPaymentAttempt.Failed -> danger
    AddPaymentAttempt.LoansChanged, is AddPaymentAttempt.AlreadyNoted -> warning
    AddPaymentAttempt.None, is AddPaymentAttempt.Running, is AddPaymentAttempt.Done -> textPrimary
}

@PreviewAtom
@Composable
private fun PaymentAttemptLinePreview() {
    EmmTheme {
        PaymentAttemptLine(state = populatedAddPaymentState().copy(attempt = AddPaymentAttempt.LoansChanged))
    }
}
