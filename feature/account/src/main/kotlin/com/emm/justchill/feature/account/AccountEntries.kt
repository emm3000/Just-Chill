package com.emm.justchill.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.accountEntries(bindings: NavHostBindings) {
    entry<AccountsRoute> {
        AccountsEntry(bindings = bindings, exit = null, onAccountAdd = {})
    }

    entry<AddAccountRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        AccountsEntry(bindings = bindings, exit = HeaderExit.Back { nav.pop() }, onAccountAdd = { nav.pop() })
    }
}

@Composable
private fun AccountsEntry(bindings: NavHostBindings, exit: HeaderExit?, onAccountAdd: () -> Unit) {
    val vm: AccountsViewModel = koinViewModel()
    val state: AccountsUiState by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(vm) { vm.onIntent(AccountsIntent.ScreenShown) }

    EffectsWhenResumed(vm.effect) { effect: AccountsEffect ->
        when (effect) {
            AccountsEffect.AccountAdded -> onAccountAdd()
        }
    }

    AccountsScreen(
        state = state,
        onIntent = vm::onIntent,
        exit = exit,
        reselections = bindings.tabStacks.reselections,
    )
}
