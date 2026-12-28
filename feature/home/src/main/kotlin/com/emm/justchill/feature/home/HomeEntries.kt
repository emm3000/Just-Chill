package com.emm.justchill.feature.home

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.homeEntries(
    bindings: NavHostBindings,
    onOpenSettings: (AppNavigator) -> Unit,
    onOpenTransaction: (AppNavigator, TransactionId) -> Unit,
    onBringCopy: (AppNavigator) -> Unit,
) {
    entry<HomeRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: HomeViewModel = koinViewModel()
        val state: HomeUiState by vm.state.collectAsStateWithLifecycle()

        LaunchedEffect(vm) { vm.onIntent(HomeIntent.ScreenShown) }

        HomeScreen(
            state = state,
            onIntent = vm::onIntent,
            onOpenSettings = { onOpenSettings(nav) },
            onOpenTransaction = { transactionId: TransactionId -> onOpenTransaction(nav, transactionId) },
            onBringCopy = { onBringCopy(nav) },
        )
    }
}
