package com.emm.justchill.feature.loan

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.feature.loan.addloan.AddLoanEntry
import com.emm.justchill.feature.loan.addloan.openAddLoanRoute
import com.emm.justchill.feature.loan.loans.LoansEffect
import com.emm.justchill.feature.loan.loans.LoansIntent
import com.emm.justchill.feature.loan.loans.LoansScreen
import com.emm.justchill.feature.loan.loans.LoansUiState
import com.emm.justchill.feature.loan.loans.LoansViewModel
import com.emm.justchill.feature.loan.personloans.PersonLoansEffect
import com.emm.justchill.feature.loan.personloans.PersonLoansIntent
import com.emm.justchill.feature.loan.personloans.PersonLoansScreen
import com.emm.justchill.feature.loan.personloans.PersonLoansUiState
import com.emm.justchill.feature.loan.personloans.PersonLoansViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.loanEntries(bindings: NavHostBindings) {
    val showError: (String) -> Unit = { message -> bindings.showMessage(message, EmmSnackbarTone.Error) }
    val showReadError: (String) -> Unit = { message ->
        bindings.showMessage(message, EmmSnackbarTone.Error) { false }
    }

    val sharePaymentRequest: (String) -> Unit = { message ->
        bindings.platform.onShareText("Compartir mensaje", message)
    }

    entry<LoansRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        LoansEntry(
            onNavigateToPerson = { person ->
                nav.push(PersonLoansRoute(person.personKey, person.personName, person.direction))
            },
            onNavigateToAddLoan = { nav.pushToTop(bindings.tabStacks.openAddLoanRoute() ?: AddLoanRoute()) },
            onBack = { nav.pop() },
        )
    }

    entry<PersonLoansRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        PersonLoansEntry(
            person = key,
            onNavigateToLoanDetail = { loanId -> nav.push(LoanDetailRoute(loanId)) },
            onNavigateToOtherDirection = { other ->
                nav.pushToTop(PersonLoansRoute(key.personKey, other.personName, other.direction))
            },
            onSharePaymentRequest = sharePaymentRequest,
            onBack = { nav.pop() },
        )
    }

    entry<LoanDetailRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        LoanDetailEntry(
            loanId = key.loanId,
            onNavigateToEditLoan = { nav.push(EditLoanRoute(key.loanId)) },
            onSharePaymentRequest = sharePaymentRequest,
            onShowError = showError,
            onShowReadError = showReadError,
            onLoanDelete = { nav.pop() },
            onBack = { nav.pop() },
        )
    }

    entry<AddLoanRoute> { key -> AddLoanEntry(route = key, bindings = bindings) }

    entry<EditLoanRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        EditLoanScreen(
            onBack = { nav.pop() },
            snackbarHostState = bindings.snackbarHostState,
            loanId = key.loanId,
        )
    }
}

@Composable
private fun LoansEntry(
    onNavigateToPerson: (LoansEffect.NavigateToPerson) -> Unit,
    onNavigateToAddLoan: () -> Unit,
    onBack: () -> Unit,
) {
    val vm: LoansViewModel = koinViewModel()
    val state: LoansUiState by vm.state.collectAsStateWithLifecycle()
    val currentNavigateToPerson: (LoansEffect.NavigateToPerson) -> Unit by rememberUpdatedState(onNavigateToPerson)
    val currentNavigateToAddLoan: () -> Unit by rememberUpdatedState(onNavigateToAddLoan)

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            is LoansEffect.NavigateToPerson -> currentNavigateToPerson(effect)
            LoansEffect.NavigateToAddLoan -> currentNavigateToAddLoan()
        }
    }

    ScreenVisibilityEffect(vm) { isShown -> if (isShown) vm.onIntent(LoansIntent.ScreenShown) }

    LoansScreen(
        state = state,
        onIntent = rememberTapsWhenResumed(vm::onIntent),
        onBack = onBack,
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun PersonLoansEntry(
    person: PersonLoansRoute,
    onNavigateToLoanDetail: (String) -> Unit,
    onNavigateToOtherDirection: (PersonLoansEffect.NavigateToOtherDirection) -> Unit,
    onSharePaymentRequest: (String) -> Unit,
    onBack: () -> Unit,
) {
    val vm: PersonLoansViewModel = koinViewModel {
        parametersOf(person.personKey, person.personName, person.direction)
    }
    val state: PersonLoansUiState by vm.state.collectAsStateWithLifecycle()
    val currentNavigateToLoanDetail: (String) -> Unit by rememberUpdatedState(onNavigateToLoanDetail)
    val currentNavigateToOtherDirection: (PersonLoansEffect.NavigateToOtherDirection) -> Unit
        by rememberUpdatedState(onNavigateToOtherDirection)
    val currentSharePaymentRequest: (String) -> Unit by rememberUpdatedState(onSharePaymentRequest)

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            is PersonLoansEffect.NavigateToLoanDetail -> currentNavigateToLoanDetail(effect.loanId)
            is PersonLoansEffect.NavigateToOtherDirection -> currentNavigateToOtherDirection(effect)
            is PersonLoansEffect.SharePaymentRequest -> currentSharePaymentRequest(effect.message)
        }
    }

    ScreenVisibilityEffect(vm) { isShown -> if (isShown) vm.onIntent(PersonLoansIntent.ScreenShown) }
    LifecycleResumeEffect(vm) {
        vm.onIntent(PersonLoansIntent.ScreenResumed)
        onPauseOrDispose { }
    }

    PersonLoansScreen(
        state = state,
        onIntent = rememberTapsWhenResumed(vm::onIntent),
        onBack = onBack,
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun LoanDetailEntry(
    loanId: String,
    onNavigateToEditLoan: () -> Unit,
    onSharePaymentRequest: (String) -> Unit,
    onShowError: (String) -> Unit,
    onShowReadError: (String) -> Unit,
    onLoanDelete: () -> Unit,
    onBack: () -> Unit,
) {
    val vm: LoanDetailViewModel = koinViewModel { parametersOf(loanId) }
    val state by vm.state.collectAsStateWithLifecycle()
    val currentNavigateToEditLoan by rememberUpdatedState(onNavigateToEditLoan)
    val currentSharePaymentRequest: (String) -> Unit by rememberUpdatedState(onSharePaymentRequest)
    val currentShowError by rememberUpdatedState(onShowError)
    val currentShowReadError: (String) -> Unit by rememberUpdatedState(onShowReadError)
    val currentLoanDelete by rememberUpdatedState(onLoanDelete)

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            is LoanDetailEffect.ShowError -> currentShowError(effect.message)
            is LoanDetailEffect.ShowReadError -> currentShowReadError(effect.message)
            is LoanDetailEffect.SharePaymentRequest -> currentSharePaymentRequest(effect.message)
            LoanDetailEffect.NavigateToEditLoan -> currentNavigateToEditLoan()
            LoanDetailEffect.LoanDeleted -> currentLoanDelete()
        }
    }

    ScreenVisibilityEffect(vm) { isShown -> vm.onIntent(LoanDetailIntent.ScreenVisibilityChanged(isShown)) }
    LifecycleResumeEffect(vm) {
        vm.onIntent(LoanDetailIntent.ScreenResumed)
        onPauseOrDispose { }
    }

    LoanDetailScreen(state = state, onIntent = vm::onIntent, onBack = onBack, modifier = Modifier.fillMaxSize())
}

@Composable
private fun ScreenVisibilityEffect(vm: ViewModel, onVisibilityChange: (Boolean) -> Unit) {
    val currentOnVisibilityChange: (Boolean) -> Unit by rememberUpdatedState(onVisibilityChange)

    DisposableEffect(vm) {
        currentOnVisibilityChange(true)
        onDispose { currentOnVisibilityChange(false) }
    }
}
