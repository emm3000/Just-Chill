package com.emm.justchill.feature.report

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import kotlinx.coroutines.flow.Flow
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.reportEntries(bindings: NavHostBindings, onAddTransaction: (AppNavigator) -> Unit) {
    entry<ReportRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        ReportEntry(
            onAddTransaction = { onAddTransaction(nav) },
            onShareText = { text -> bindings.platform.onShareText(ReportCopy.SHARE, text) },
            onShowError = { message -> bindings.showMessage(message, EmmSnackbarTone.Error) { false } },
            reselections = bindings.tabStacks.reselections,
        )
    }
}

@Composable
private fun ReportEntry(
    onAddTransaction: () -> Unit,
    onShareText: (String) -> Unit,
    onShowError: (String) -> Unit,
    reselections: Flow<BottomBarRoute>,
) {
    val vm: ReportViewModel = koinViewModel()
    val currentOnShareText by rememberUpdatedState(onShareText)
    val currentOnShowError by rememberUpdatedState(onShowError)

    LaunchedEffect(vm) { vm.onIntent(ReportIntent.ScreenShown) }

    LaunchedEffect(vm) {
        vm.effect.collect { effect ->
            when (effect) {
                is ReportEffect.ShowError -> currentOnShowError(effect.message)
                is ReportEffect.ShareReport -> currentOnShareText(effect.text)
            }
        }
    }

    ReportScreen(vm = vm, onAddTransaction = onAddTransaction, reselections = reselections)
}
