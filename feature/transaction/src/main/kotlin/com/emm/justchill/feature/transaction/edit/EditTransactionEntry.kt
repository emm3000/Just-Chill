package com.emm.justchill.feature.transaction.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.ResultEffect
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.feature.transaction.EditTransactionRoute
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.SplitSpendRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun EditTransactionEntry(
    route: EditTransactionRoute,
    nav: AppNavigator,
    bindings: NavHostBindings,
    onAddNewCategory: (NewCategoryRequest) -> Unit,
    onAddNewAccount: () -> Unit,
) {
    val vm: EditTransactionViewModel = koinViewModel(parameters = { parametersOf(route.transactionId) })
    val state: EditTransactionUiState by vm.state.collectAsStateWithLifecycle()
    val onOpenPage: (EditTransactionIntent) -> Unit = rememberTapsWhenResumed(vm::onIntent)

    ResultEffect(bindings.results.createdCategory, isMine = { it.isFor(route) }) { created ->
        vm.onIntent(EditTransactionIntent.PickedOnAnotherPage(EditTransactionIntent.CategoryPicked(created.category)))
    }

    ResultEffect(bindings.results.createdAccount, isMine = { it.isFor(route) }) { created ->
        vm.onIntent(EditTransactionIntent.PickedOnAnotherPage(EditTransactionIntent.AccountPicked(created.accountId)))
    }

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            EditTransactionEffect.NavigateBack -> nav.pop()

            EditTransactionEffect.MovementSaved -> {
                nav.pop()
                bindings.showMessage(text = "Cambios guardados", tone = EmmSnackbarTone.Success)
            }

            EditTransactionEffect.OpenSplit -> nav.push(SplitSpendRoute(route.transactionId))

            is EditTransactionEffect.MovementDeleted -> {
                nav.pop()
                bindings.showUndoable(effect.movement.notice(), pageAfterUndo = null) { effect.movement.undo() }
            }
        }
    }

    EditTransactionScreen(
        state = state,
        onIntent = vm::onIntent,
        onSplit = { onOpenPage(EditTransactionIntent.SplitClicked) },
        onAddNewCategory = onAddNewCategory,
        onAddNewAccount = onAddNewAccount,
    )
}
