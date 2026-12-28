package com.emm.justchill.feature.loan.addloan

import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.loan.AddLoanRoute
import com.emm.justchill.feature.loan.TakenBackLoan
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun AddLoanEntry(route: AddLoanRoute, bindings: NavHostBindings) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
    val undoRepository: LoanUndoRepository = koinInject()

    AddLoanScreen(
        vm = koinViewModel { parametersOf(route.takenBack) },
        onClose = { nav.pop() },
        onSave = { loan -> if (bindings.popFrom(route, nav)) bindings.tell(loan, undoRepository) },
    )
}

internal fun TabBackStacks.openAddLoanRoute(): AddLoanRoute? =
    currentStack.filterIsInstance<AddLoanRoute>().lastOrNull()

private fun NavHostBindings.popFrom(page: AddLoanRoute, nav: AppNavigator): Boolean {
    if (tabStacks.currentRoute != page) return false
    nav.pop()
    return tabStacks.currentRoute != page
}

private fun NavHostBindings.tell(loan: SavedLoan, undoRepository: LoanUndoRepository) {
    val text: String = loan.savedWords()
    val undoable: Loan? = loan.undoable

    if (undoable == null) {
        showMessage(text = text, tone = EmmSnackbarTone.Success)
    } else {
        showUndoable(text = text, pageAfterUndo = AddLoanRoute(takenBack = undoable.takenBack())) {
            undoRepository.undoSave(undoable)
        }
    }
}

private fun Loan.takenBack(): TakenBackLoan = TakenBackLoan(
    loanId = id.value,
    direction = direction,
    personName = personName,
    cents = principal.cents,
    interestBps = interestBps,
    lentAt = lentAt,
    note = note,
)
