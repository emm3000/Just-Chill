package com.emm.justchill.feature.loan.editloan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.loan.EditLoanRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun EditLoanEntry(route: EditLoanRoute, bindings: NavHostBindings) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
    val vm: EditLoanViewModel = koinViewModel(parameters = { parametersOf(route.loanId) })
    val state: EditLoanUiState by vm.state.collectAsStateWithLifecycle()

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            EditLoanEffect.NavigateBack -> nav.pop()

            EditLoanEffect.LoanSaved -> {
                nav.pop()
                bindings.showMessage(text = "Cambios guardados", tone = EmmSnackbarTone.Success)
            }

            is EditLoanEffect.LoanDeleted -> {
                nav.pop()
                bindings.showUndoable(effect.deleted.notice(state.today), pageAfterUndo = null) {
                    effect.deleted.undo()
                }
            }
        }
    }

    EditLoanScreen(state = state, onIntent = vm::onIntent)
}
