package com.emm.justchill.feature.transaction.split

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.transaction.SplitSpendRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.splitSpendEntries(bindings: NavHostBindings) {
    entry<SplitSpendRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: SplitSpendViewModel = koinViewModel(parameters = { parametersOf(key.transactionId) })
        val state: SplitSpendUiState by vm.state.collectAsStateWithLifecycle()

        EffectsWhenResumed(vm.effect) { effect ->
            when (effect) {
                SplitSpendEffect.NavigateBack -> nav.pop()

                is SplitSpendEffect.SplitSaved -> {
                    nav.leaveForHome()
                    bindings.showMessage(effect.notice(), EmmSnackbarTone.Success)
                }

                SplitSpendEffect.SpendGone -> {
                    nav.leaveForHome()
                    bindings.showMessage("Ese gasto ya no está", EmmSnackbarTone.Error)
                }
            }
        }

        SplitSpendScreen(
            state = state,
            onIntent = vm::onIntent,
            onSave = dropUnlessResumed { vm.onIntent(SplitSpendIntent.SaveClicked) },
        )
    }
}

private fun AppNavigator.leaveForHome() {
    pop()
    popToHome()
}
