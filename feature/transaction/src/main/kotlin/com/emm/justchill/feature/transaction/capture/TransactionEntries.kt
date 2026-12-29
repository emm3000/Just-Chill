package com.emm.justchill.feature.transaction.capture

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.ResultEffect
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.transaction.AddTransactionRoute
import com.emm.justchill.feature.transaction.EditTransactionRoute
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.edit.EditTransactionEntry
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.transactionEntries(
    bindings: NavHostBindings,
    onAddNewAccount: (AppNavigator) -> Unit,
    onAddNewCategory: (AppNavigator, NewCategoryRequest) -> Unit,
) {
    entry<AddTransactionRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: AddTransactionViewModel = koinViewModel()

        LaunchedEffect(key) { vm.onIntent(key.openingIntent()) }

        ResultEffect(bindings.results.createdCategory, isMine = { it.isFor(key) }) { created ->
            vm.onIntent(AddTransactionIntent.OnCategoryPicked(created.category))
        }

        ResultEffect(bindings.results.createdAccount, isMine = { it.isFor(key) }) { created ->
            vm.onIntent(AddTransactionIntent.OnAccountSelected(created.accountId))
        }

        ResultEffect(bindings.results.padType) { type ->
            vm.onIntent(AddTransactionIntent.OnPadRequested(type))
        }

        AddTransactionScreen(
            vm = vm,
            onClose = { nav.pop() },
            onSave = { saved ->
                val isPadWanted: Boolean = bindings.results.padType.pending != null || !vm.state.value.isSaved
                when {
                    isPadWanted -> bindings.tell(saved.copy(undo = null))
                    nav.popToHome() -> bindings.tell(saved)
                }
            },
            onAddNewCategory = { request -> onAddNewCategory(nav, request) },
            onAddNewAccount = { onAddNewAccount(nav) },
        )
    }

    entry<EditTransactionRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)

        EditTransactionEntry(
            route = key,
            nav = nav,
            bindings = bindings,
            onAddNewCategory = { request -> onAddNewCategory(nav, request) },
            onAddNewAccount = { onAddNewAccount(nav) },
        )
    }
}

private fun AddTransactionRoute.openingIntent(): AddTransactionIntent = if (takenBack == null) {
    AddTransactionIntent.OnPreselected(preselectedType)
} else {
    AddTransactionIntent.OnTakenBack(takenBack)
}

private fun NavHostBindings.tell(saved: AddTransactionEffect.TransactionSaved) {
    val movement: SavedMovement = saved.movement
    val place: String = if (movement.categoryName == null) "sin categoría" else "en ${movement.categoryName}"
    val text: String = "Guardaste ${movement.amount.balanceFormatted()} $place"
    val undo: Undo? = saved.undo

    results.savedMonth.post(movement.month)
    if (undo == null) {
        showMessage(text = text, tone = EmmSnackbarTone.Success)
    } else {
        val pad = AddTransactionRoute(takenBack = movement.undoable?.takenBack())
        showUndoable(text = text, pageAfterUndo = pad) { undo() }
    }
}
