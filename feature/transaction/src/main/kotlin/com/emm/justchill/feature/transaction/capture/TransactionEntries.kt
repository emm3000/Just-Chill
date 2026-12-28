package com.emm.justchill.feature.transaction.capture

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.ResultEffect
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.transaction.AddTransactionRoute
import com.emm.justchill.feature.transaction.EditTransactionRoute
import com.emm.justchill.feature.transaction.SplitSpendRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.transactionEntries(
    bindings: NavHostBindings,
    onAddNewAccount: (AppNavigator) -> Unit,
    onAddNewCategory: (AppNavigator, CategoryType) -> Unit,
) {
    entry<AddTransactionRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: AddTransactionViewModel = koinViewModel()

        LaunchedEffect(key) {
            vm.onIntent(
                AddTransactionIntent.OnPreselected(
                    accountId = key.preselectedAccountId,
                    type = key.preselectedType,
                ),
            )
        }

        ResultEffect(bindings.results.createdCategory, isMine = { it.isFor(key) }) { created ->
            vm.onIntent(AddTransactionIntent.OnCategoryPicked(created.category))
        }

        AddTransactionScreen(
            vm = vm,
            onClose = { nav.pop() },
            onSaved = { movement -> if (nav.popToHome()) bindings.tell(movement) },
            onAddNewCategory = { categoryType -> onAddNewCategory(nav, categoryType) },
            onAddNewAccount = { onAddNewAccount(nav) },
        )
    }

    entry<EditTransactionRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: EditTransactionViewModel = koinViewModel(parameters = { parametersOf(key.transactionId) })

        ResultEffect(bindings.results.createdCategory, isMine = { it.isFor(key) }) { created ->
            vm.onIntent(EditTransactionIntent.OnNewValueFromOthers(created.category))
        }

        EditTransaction(
            transactionId = key.transactionId,
            onBack = { nav.pop() },
            snackbarHostState = bindings.snackbarHostState,
            onAddNewCategory = { categoryType -> onAddNewCategory(nav, categoryType) },
            onSplit = { nav.push(SplitSpendRoute(key.transactionId)) },
            onAddNewAccount = { onAddNewAccount(nav) },
            vm = vm,
        )
    }
}

private fun NavHostBindings.tell(movement: SavedMovement) {
    results.savedMonth.post(movement.month)
    showMessage(
        text = "Guardaste ${movement.amount.balanceFormatted()} en ${movement.categoryName}",
        tone = EmmSnackbarTone.Success,
    )
}
