package com.emm.justchill.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.CreatedAccount
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.accountEntries(bindings: NavHostBindings) {
    entry<AccountsRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        AccountsEntry(onBack = nav::pop, onAccountAdd = {})
    }

    entry<AddAccountRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        AccountsEntry(
            onBack = nav::pop,
            onAccountAdd = { accountId ->
                nav.popToFormAwaitingResult()?.let { form ->
                    bindings.results.createdAccount.post(CreatedAccount(accountId, form))
                }
            },
        )
    }
}

@Composable
private fun AccountsEntry(onBack: () -> Unit, onAccountAdd: (AccountId) -> Unit) {
    val vm: AccountsViewModel = koinViewModel()
    val state: AccountsUiState by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(vm) { vm.onIntent(AccountsIntent.ScreenShown) }

    EffectsWhenResumed(vm.effect) { effect: AccountsEffect ->
        when (effect) {
            is AccountsEffect.AccountAdded -> onAccountAdd(effect.accountId)
        }
    }

    AccountsScreen(
        state = state,
        onIntent = vm::onIntent,
        exit = HeaderExit.Back(onBack),
    )
}
