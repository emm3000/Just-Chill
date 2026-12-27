package com.emm.justchill.feature.transaction.list

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.transaction.EditTransactionRoute
import com.emm.justchill.feature.transaction.SeeTransactionRoute
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.seeTransactionsEntries(
    bindings: NavHostBindings,
    savedMonth: () -> YearMonth?,
    onSavedMonthConsumed: () -> Unit,
) {
    entry<SeeTransactionRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: SeeTransactionsViewModel = koinViewModel()

        LaunchedEffect(vm) {
            vm.effect.collect { effect ->
                when (effect) {
                    is SeeTransactionsEffect.ShowError -> bindings.snackbarHostState.showEmmSnackbar(
                        message = effect.message,
                        tone = EmmSnackbarTone.Error,
                    )
                }
            }
        }

        LaunchedEffect(savedMonth()) {
            savedMonth()?.let { month ->
                vm.onIntent(SeeTransactionsIntent.OnMonthSelected(month))
                onSavedMonthConsumed()
            }
        }

        SeeTransactionsScreen(
            onEditTransaction = { id ->
                nav.push(EditTransactionRoute(id))
            },
            vm = vm,
            reselections = bindings.tabStacks.reselections,
        )
    }
}
