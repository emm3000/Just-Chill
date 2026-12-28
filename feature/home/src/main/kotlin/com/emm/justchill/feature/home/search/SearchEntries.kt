package com.emm.justchill.feature.home.search

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.home.SearchRoute
import org.koin.compose.viewmodel.koinViewModel

internal fun EntryProviderScope<NavKey>.searchEntries(
    bindings: NavHostBindings,
    onOpenTransaction: (AppNavigator, TransactionId) -> Unit,
) {
    entry<SearchRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: SearchViewModel = koinViewModel()
        val state: SearchUiState by vm.state.collectAsStateWithLifecycle()

        LaunchedEffect(vm) { vm.onIntent(SearchIntent.ScreenShown) }

        SearchScreen(
            state = state,
            onIntent = vm::onIntent,
            onBack = nav::pop,
            onOpenTransaction = { transactionId: TransactionId -> onOpenTransaction(nav, transactionId) },
        )
    }
}
