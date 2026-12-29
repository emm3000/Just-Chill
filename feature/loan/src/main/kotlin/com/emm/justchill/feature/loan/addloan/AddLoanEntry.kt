package com.emm.justchill.feature.loan.addloan

import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.loan.AddLoanRoute
import com.emm.justchill.feature.loan.TakenBackLoan
import com.emm.justchill.feature.loan.popFrom
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun AddLoanEntry(route: AddLoanRoute, bindings: NavHostBindings) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)

    AddLoanScreen(
        vm = koinViewModel { parametersOf(route.takenBack) },
        onClose = { nav.pop() },
        onSave = { saved -> if (bindings.popFrom(route, nav)) bindings.tell(saved) },
    )
}

private fun NavHostBindings.tell(saved: AddLoanEffect.LoanSaved) {
    val text: String = saved.loan.savedWords()
    val undo: Undo? = saved.undo

    if (undo == null) {
        showMessage(text = text, tone = EmmSnackbarTone.Success)
    } else {
        val pad = AddLoanRoute(takenBack = saved.loan.undoable?.takenBack())
        showUndoable(text = text, pageAfterUndo = pad) { undo() }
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
