package com.emm.justchill.feature.loan.editpayment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.loan.EditPaymentRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun EditPaymentEntry(route: EditPaymentRoute, bindings: NavHostBindings) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
    val vm: EditPaymentViewModel = koinViewModel(parameters = { parametersOf(route.paymentId) })
    val state: EditPaymentUiState by vm.state.collectAsStateWithLifecycle()

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            EditPaymentEffect.NavigateBack -> nav.pop()

            EditPaymentEffect.PaymentSaved -> {
                nav.pop()
                bindings.showMessage(text = "Cambios guardados", tone = EmmSnackbarTone.Success)
            }

            is EditPaymentEffect.PaymentDeleted -> {
                nav.pop()
                bindings.showUndoable(effect.deleted.notice(state.today), pageAfterUndo = null) {
                    effect.deleted.undo()
                }
            }
        }
    }

    EditPaymentScreen(state = state, onIntent = vm::onIntent)
}
