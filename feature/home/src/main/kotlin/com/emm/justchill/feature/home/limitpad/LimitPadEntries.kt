package com.emm.justchill.feature.home.limitpad

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.home.LimitPadRoute
import org.koin.compose.viewmodel.koinViewModel

internal fun EntryProviderScope<NavKey>.limitPadEntries(bindings: NavHostBindings) {
    entry<LimitPadRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: LimitPadViewModel = koinViewModel()
        val state: LimitPadUiState by vm.state.collectAsStateWithLifecycle()

        LaunchedEffect(vm) { vm.onIntent(LimitPadIntent.ScreenShown) }
        EffectsWhenResumed(vm.effect) { effect: LimitPadEffect ->
            when (effect) {
                LimitPadEffect.NavigateBack -> nav.pop()
            }
        }

        LimitPadScreen(state = state, onIntent = vm::onIntent, onBack = nav::pop)
    }
}
