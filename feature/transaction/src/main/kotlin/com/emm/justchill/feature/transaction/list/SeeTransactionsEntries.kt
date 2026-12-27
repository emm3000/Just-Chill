package com.emm.justchill.feature.transaction.list

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.transaction.EditTransactionRoute
import com.emm.justchill.feature.transaction.SeeTransactionRoute
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.seeTransactionsEntries(bindings: NavHostBindings) {
    entry<SeeTransactionRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: SeeTransactionsViewModel = koinViewModel()

        LaunchedEffect(vm) {
            vm.effect.collect { effect ->
                when (effect) {
                    is SeeTransactionsEffect.ShowError -> bindings.showMessage(effect.message, EmmSnackbarTone.Error)
                }
            }
        }

        SeeTransactionsScreen(
            onEditTransaction = { id ->
                nav.push(EditTransactionRoute(id))
            },
            vm = vm,
            reselections = bindings.tabStacks.reselections,
            savedMonth = bindings.results.savedMonth,
        )
    }
}
