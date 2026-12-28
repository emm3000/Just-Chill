package com.emm.justchill.feature.transaction.split

import androidx.compose.material.icons.rounded.Error
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.feature.transaction.SplitSpendRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.splitSpendEntries(bindings: NavHostBindings) {
    entry<SplitSpendRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: SplitSpendViewModel = koinViewModel(parameters = { parametersOf(key.transactionId) })
        val state: SplitSpendUiState by vm.state.collectAsStateWithLifecycle()
        val onSaveWhenResumed: (SplitSpendIntent) -> Unit = rememberTapsWhenResumed(vm::onIntent)

        EffectsWhenResumed(vm.effect) { effect ->
            nav.leaveTheSplit()
            when (effect) {
                is SplitSpendEffect.SplitSaved -> bindings.showMessage(effect.notice(), EmmSnackbarTone.Success)
                SplitSpendEffect.SpendGone -> bindings.showMessage("Ese gasto ya no está", EmmSnackbarTone.Error)
            }
        }

        SplitSpendScreen(
            state = state,
            onIntent = vm::onIntent,
            onSave = { onSaveWhenResumed(SplitSpendIntent.SaveClicked) },
            onBack = { nav.pop() },
        )
    }
}

private fun AppNavigator.leaveTheSplit() {
    pop()
    popToHome()
}
