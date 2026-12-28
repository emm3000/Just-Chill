package com.emm.justchill.feature.loan.addpayment

import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.loan.AddPaymentRoute
import com.emm.justchill.feature.loan.TakenBackPayment
import com.emm.justchill.feature.loan.popFrom
import kotlinx.coroutines.flow.filterIsInstance
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun AddPaymentEntry(route: AddPaymentRoute, bindings: NavHostBindings) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
    val undoRepository: LoanPaymentUndoRepository = koinInject()

    AddPaymentScreen(
        vm = koinViewModel { parametersOf(route) },
        onClose = { nav.pop() },
        onSave = { payment -> if (bindings.popFrom(route, nav)) bindings.tell(payment, route, undoRepository) },
    )
}

internal fun TabBackStacks.paymentPadFor(
    personKey: String,
    personName: String,
    direction: LoanDirection,
): AddPaymentRoute = currentStack.filterIsInstance<AddPaymentRoute>()
    .lastOrNull()
    ?.takeIf { pad: AddPaymentRoute -> pad.personKey == personKey && pad.direction == direction }
    ?: AddPaymentRoute(personKey, personName, direction)

private fun NavHostBindings.tell(
    payment: SavedPayment,
    route: AddPaymentRoute,
    undoRepository: LoanPaymentUndoRepository,
) {
    val text: String = payment.savedWords()

    if (payment.undoable.isEmpty()) {
        showMessage(text = text, tone = EmmSnackbarTone.Success)
    } else {
        showUndoable(text = text, pageAfterUndo = route.copy(takenBack = payment.takenBack())) {
            undoRepository.undoSave(payment.undoable)
        }
    }
}

private fun SavedPayment.takenBack(): TakenBackPayment {
    val first: LoanPayment = undoable.first()
    return TakenBackPayment(
        paymentId = first.id.value,
        cents = amount.cents,
        method = first.method,
        paidAt = first.paidAt,
        note = first.note,
    )
}
