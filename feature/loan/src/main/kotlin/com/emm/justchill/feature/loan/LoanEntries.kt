package com.emm.justchill.feature.loan

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.loanEntries(bindings: NavHostBindings) {
    val showError: (String) -> Unit = { message -> bindings.showMessage(message, EmmSnackbarTone.Error) }

    entry<LoansRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        LoansEntry(
            onNavigateToPerson = { personKey, personName -> nav.push(PersonLoansRoute(personKey, personName)) },
            onNavigateToAddLoan = { nav.push(AddEditLoanRoute()) },
            onShowError = showError,
            onBack = { nav.pop() },
        )
    }

    entry<PersonLoansRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        PersonLoansEntry(
            personKey = key.personKey,
            personName = key.personName,
            onNavigateToLoanDetail = { loanId -> nav.push(LoanDetailRoute(loanId)) },
            onShowError = showError,
            onBack = { nav.pop() },
        )
    }

    entry<LoanDetailRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        LoanDetailEntry(
            loanId = key.loanId,
            onNavigateToEditLoan = { nav.push(AddEditLoanRoute(key.loanId)) },
            onShowError = showError,
            onLoanDelete = { nav.pop() },
            onBack = { nav.pop() },
        )
    }

    entry<AddEditLoanRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        AddEditLoanScreen(
            onBack = { nav.pop() },
            snackbarHostState = bindings.snackbarHostState,
            loanId = key.loanId,
        )
    }
}

@Composable
private fun LoansEntry(
    onNavigateToPerson: (String, String) -> Unit,
    onNavigateToAddLoan: () -> Unit,
    onShowError: (String) -> Unit,
    onBack: () -> Unit,
) {
    val vm: LoansViewModel = koinViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val currentNavigateToPerson by rememberUpdatedState(onNavigateToPerson)
    val currentNavigateToAddLoan by rememberUpdatedState(onNavigateToAddLoan)
    val currentShowError by rememberUpdatedState(onShowError)

    LaunchedEffect(vm) {
        vm.effect.collect { effect ->
            when (effect) {
                is LoansEffect.NavigateToPerson -> currentNavigateToPerson(effect.personKey, effect.personName)
                LoansEffect.NavigateToAddLoan -> currentNavigateToAddLoan()
                is LoansEffect.ShowError -> currentShowError(effect.message)
            }
        }
    }

    LoansScreen(state = state, onIntent = vm::onIntent, onBack = onBack, modifier = Modifier.fillMaxSize())
}

@Composable
private fun PersonLoansEntry(
    personKey: String,
    personName: String,
    onNavigateToLoanDetail: (String) -> Unit,
    onShowError: (String) -> Unit,
    onBack: () -> Unit,
) {
    val vm: PersonLoansViewModel = koinViewModel { parametersOf(personKey, personName) }
    val state by vm.state.collectAsStateWithLifecycle()
    val currentNavigateToLoanDetail by rememberUpdatedState(onNavigateToLoanDetail)
    val currentShowError by rememberUpdatedState(onShowError)

    LaunchedEffect(vm) {
        vm.effect.collect { effect ->
            when (effect) {
                is PersonLoansEffect.NavigateToLoanDetail -> currentNavigateToLoanDetail(effect.loanId)
                is PersonLoansEffect.ShowError -> currentShowError(effect.message)
            }
        }
    }

    PersonLoansScreen(state = state, onIntent = vm::onIntent, onBack = onBack, modifier = Modifier.fillMaxSize())
}

@Composable
private fun LoanDetailEntry(
    loanId: String,
    onNavigateToEditLoan: () -> Unit,
    onShowError: (String) -> Unit,
    onLoanDelete: () -> Unit,
    onBack: () -> Unit,
) {
    val vm: LoanDetailViewModel = koinViewModel { parametersOf(loanId) }
    val state by vm.state.collectAsStateWithLifecycle()
    val currentNavigateToEditLoan by rememberUpdatedState(onNavigateToEditLoan)
    val currentShowError by rememberUpdatedState(onShowError)
    val currentLoanDelete by rememberUpdatedState(onLoanDelete)

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            is LoanDetailEffect.ShowError -> currentShowError(effect.message)
            LoanDetailEffect.NavigateToEditLoan -> currentNavigateToEditLoan()
            LoanDetailEffect.LoanDeleted -> currentLoanDelete()
        }
    }

    LoanDetailScreen(state = state, onIntent = vm::onIntent, onBack = onBack, modifier = Modifier.fillMaxSize())
}
