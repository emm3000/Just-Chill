package com.emm.justchill.feature.home

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.ResultEffect
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.home.limitpad.limitPadEntries
import com.emm.justchill.feature.home.search.searchEntries
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.homeEntries(
    bindings: NavHostBindings,
    onOpenSettings: (AppNavigator) -> Unit,
    onOpenTransaction: (AppNavigator, TransactionId) -> Unit,
    bringCopyHost: @Composable (
        page: @Composable (isBringing: Boolean, onBringCopy: () -> Unit) -> Unit,
    ) -> Unit,
) {
    entry<HomeRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: HomeViewModel = koinViewModel()
        val state: HomeUiState by vm.state.collectAsStateWithLifecycle()
        val listState: LazyListState = rememberListPlaceOf(state.placeKey)

        LaunchedEffect(vm) { vm.onIntent(HomeIntent.ScreenShown) }
        ResultEffect(bindings.results.savedMonth) { month: YearMonth ->
            vm.onIntent(HomeIntent.MovementSaved(month))
            listState.requestScrollToItem(0)
        }
        TabReselectedEffect(HomeRoute, bindings.tabStacks.reselections) { listState.animateScrollToItem(0) }

        CopyHostedUntilTold(state = state, onIntent = vm::onIntent, host = bringCopyHost) {
                isBringing: Boolean,
                onBringCopy: () -> Unit,
            ->
            HomeScreen(
                state = state,
                onIntent = vm::onIntent,
                onOpenSearch = { nav.push(SearchRoute) },
                onOpenSettings = { onOpenSettings(nav) },
                onOpenTransaction = { transactionId: TransactionId -> onOpenTransaction(nav, transactionId) },
                onOpenLimitPad = { nav.push(LimitPadRoute) },
                isBringingCopy = isBringing,
                onBringCopy = onBringCopy,
                listState = listState,
            )
        }
    }
    searchEntries(bindings = bindings, onOpenTransaction = onOpenTransaction)
    limitPadEntries(bindings)
}
