package com.emm.justchill.feature.loan.addpayment

import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.loan.AddPaymentRoute
import com.emm.justchill.feature.loan.TakenBackPayment
import com.emm.justchill.feature.loan.popFrom
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun AddPaymentEntry(route: AddPaymentRoute, bindings: NavHostBindings) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)

    AddPaymentScreen(
        vm = koinViewModel { parametersOf(route) },
        onClose = { nav.pop() },
        onSave = { saved -> if (bindings.popFrom(route, nav)) bindings.tell(saved, route) },
    )
}

private fun NavHostBindings.tell(saved: AddPaymentEffect.PaymentSaved, route: AddPaymentRoute) {
    val text: String = saved.payment.savedWords()
    val undo: Undo? = saved.undo

    if (undo == null) {
        showMessage(text = text, tone = EmmSnackbarTone.Success)
    } else {
        val pad: AddPaymentRoute = route.copy(takenBack = saved.payment.takenBack())
        showUndoable(text = text, pageAfterUndo = pad) { undo() }
    }
}

private fun SavedPayment.takenBack(): TakenBackPayment? = undoable?.first()?.let { first: LoanPayment ->
    TakenBackPayment(
        paymentId = first.id.value,
        cents = amount.cents,
        method = first.method,
        paidAt = first.paidAt,
        note = first.note,
    )
}
