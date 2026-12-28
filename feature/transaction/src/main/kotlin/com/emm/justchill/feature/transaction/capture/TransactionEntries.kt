package com.emm.justchill.feature.transaction.capture

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.ResultEffect
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.transaction.AddTransactionRoute
import com.emm.justchill.feature.transaction.EditTransactionRoute
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.SplitSpendRoute
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.transactionEntries(
    bindings: NavHostBindings,
    onAddNewAccount: (AppNavigator) -> Boolean,
    onAddNewCategory: (AppNavigator, NewCategoryRequest) -> Boolean,
) {
    entry<AddTransactionRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: AddTransactionViewModel = koinViewModel()

        val undoRepository: TransactionUndoRepository = koinInject()

        LaunchedEffect(key) { vm.onIntent(key.openingIntent()) }

        ResultEffect(bindings.results.createdCategory, isMine = { it.isFor(key) }) { created ->
            vm.onIntent(AddTransactionIntent.OnCategoryPicked(created.category))
        }

        ResultEffect(bindings.results.padType) { type ->
            vm.onIntent(AddTransactionIntent.OnPadRequested(type))
        }

        AddTransactionScreen(
            vm = vm,
            onClose = { nav.pop() },
            onSave = { movement ->
                val isPadWanted: Boolean = bindings.results.padType.pending != null || !vm.state.value.isSaved
                when {
                    isPadWanted -> bindings.tell(movement.copy(undoable = null), undoRepository)
                    nav.popToHome() -> bindings.tell(movement, undoRepository)
                }
            },
            onAddNewCategory = { request -> onAddNewCategory(nav, request) },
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
            onAddNewCategory = { type ->
                onAddNewCategory(nav, NewCategoryRequest(type = type, name = "", amountToSave = null))
            },
            onSplit = { nav.push(SplitSpendRoute(key.transactionId)) },
            onAddNewAccount = { onAddNewAccount(nav) },
            vm = vm,
        )
    }
}

private fun AddTransactionRoute.openingIntent(): AddTransactionIntent = if (takenBack == null) {
    AddTransactionIntent.OnPreselected(preselectedType)
} else {
    AddTransactionIntent.OnTakenBack(takenBack)
}

private fun NavHostBindings.tell(movement: SavedMovement, undoRepository: TransactionUndoRepository) {
    val place: String = if (movement.categoryName == null) "sin categoría" else "en ${movement.categoryName}"
    val text: String = "Guardaste ${movement.amount.balanceFormatted()} $place"
    val save: UndoableSave? = movement.undoable

    results.savedMonth.post(movement.month)
    if (save == null) {
        showMessage(text = text, tone = EmmSnackbarTone.Success)
    } else {
        showUndoable(text = text, pageAfterUndo = AddTransactionRoute(takenBack = save.takenBack())) {
            undoRepository.undoSave(save.transactionId, save.written)
        }
    }
}
