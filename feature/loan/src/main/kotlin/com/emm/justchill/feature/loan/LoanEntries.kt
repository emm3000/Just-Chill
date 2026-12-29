package com.emm.justchill.feature.loan

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.feature.loan.addloan.AddLoanEntry
import com.emm.justchill.feature.loan.addloan.openAddLoanRoute
import com.emm.justchill.feature.loan.addpayment.AddPaymentEntry
import com.emm.justchill.feature.loan.addpayment.paymentPadFor
import com.emm.justchill.feature.loan.editloan.EditLoanEntry
import com.emm.justchill.feature.loan.editpayment.EditPaymentEntry
import com.emm.justchill.feature.loan.loans.LoansEffect
import com.emm.justchill.feature.loan.loans.LoansIntent
import com.emm.justchill.feature.loan.loans.LoansScreen
import com.emm.justchill.feature.loan.loans.LoansUiState
import com.emm.justchill.feature.loan.loans.LoansViewModel
import com.emm.justchill.feature.loan.personloans.LoanRecord
import com.emm.justchill.feature.loan.personloans.OpenPaymentRequest
import com.emm.justchill.feature.loan.personloans.PersonLoansEffect
import com.emm.justchill.feature.loan.personloans.PersonLoansIntent
import com.emm.justchill.feature.loan.personloans.PersonLoansScreen
import com.emm.justchill.feature.loan.personloans.PersonLoansUiState
import com.emm.justchill.feature.loan.personloans.PersonLoansViewModel
import kotlinx.coroutines.flow.Flow
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.loanEntries(bindings: NavHostBindings) {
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
            reselections = bindings.tabStacks.reselections,
        )
    }

    entry<PersonLoansRoute> { key ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        PersonLoansEntry(
            person = key,
            onOpenRecord = { record -> nav.push(record.editorRoute()) },
            onNavigateToOtherDirection = { other ->
                nav.pushToTop(PersonLoansRoute(key.personKey, other.personName, other.direction))
            },
            onNavigateToPaymentPad = { personName ->
                nav.pushToTop(bindings.tabStacks.paymentPadFor(key.personKey, personName, key.direction))
            },
            onSharePaymentRequest = sharePaymentRequest,
            onCopyPaymentRequest = bindings::tellTheCopyWhereThePhoneDoesNot,
            onBack = { nav.pop() },
        )
    }

    entry<AddLoanRoute> { key -> AddLoanEntry(route = key, bindings = bindings) }

    entry<AddPaymentRoute> { key -> AddPaymentEntry(route = key, bindings = bindings) }

    entry<EditLoanRoute> { key -> EditLoanEntry(route = key, bindings = bindings) }

    entry<EditPaymentRoute> { key -> EditPaymentEntry(route = key, bindings = bindings) }
}

private fun LoanRecord.editorRoute(): AppRoute = when (this) {
    is LoanRecord.Debt -> EditLoanRoute(loanId.value)
    is LoanRecord.Payment -> EditPaymentRoute(paymentId.value)
}

@Composable
private fun LoansEntry(
    onNavigateToPerson: (LoansEffect.NavigateToPerson) -> Unit,
    onNavigateToAddLoan: () -> Unit,
    reselections: Flow<BottomBarRoute>,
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
        modifier = Modifier.fillMaxSize(),
        reselections = reselections,
    )
}

private fun NavHostBindings.tellTheCopyWhereThePhoneDoesNot() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) showMessage("Mensaje copiado", EmmSnackbarTone.Success)
}

@Composable
private fun PersonLoansEntry(
    person: PersonLoansRoute,
    onOpenRecord: (LoanRecord) -> Unit,
    onNavigateToOtherDirection: (PersonLoansEffect.NavigateToOtherDirection) -> Unit,
    onNavigateToPaymentPad: (String) -> Unit,
    onSharePaymentRequest: (String) -> Unit,
    onCopyPaymentRequest: () -> Unit,
    onBack: () -> Unit,
) {
    val vm: PersonLoansViewModel = koinViewModel {
        parametersOf(person.personKey, person.personName, person.direction)
    }
    val state: PersonLoansUiState by vm.state.collectAsStateWithLifecycle()
    val currentOpenRecord: (LoanRecord) -> Unit by rememberUpdatedState(onOpenRecord)
    val currentNavigateToOtherDirection: (PersonLoansEffect.NavigateToOtherDirection) -> Unit
        by rememberUpdatedState(onNavigateToOtherDirection)
    val currentNavigateToPaymentPad: (String) -> Unit by rememberUpdatedState(onNavigateToPaymentPad)
    val currentSharePaymentRequest: (String) -> Unit by rememberUpdatedState(onSharePaymentRequest)
    val currentCopyPaymentRequest: () -> Unit by rememberUpdatedState(onCopyPaymentRequest)
    val clipboard: Clipboard = LocalClipboard.current

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            is PersonLoansEffect.OpenRecord -> currentOpenRecord(effect.record)

            is PersonLoansEffect.NavigateToOtherDirection -> currentNavigateToOtherDirection(effect)

            is PersonLoansEffect.NavigateToPaymentPad -> currentNavigateToPaymentPad(effect.personName)

            is PersonLoansEffect.SharePaymentRequest -> currentSharePaymentRequest(effect.message)

            is PersonLoansEffect.CopyPaymentRequest -> {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Mensaje", effect.message)))
                currentCopyPaymentRequest()
            }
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
    OpenPaymentRequest(state = state, onIntent = vm::onIntent)
}

@Composable
private fun ScreenVisibilityEffect(vm: ViewModel, onVisibilityChange: (Boolean) -> Unit) {
    val currentOnVisibilityChange: (Boolean) -> Unit by rememberUpdatedState(onVisibilityChange)

    DisposableEffect(vm) {
        currentOnVisibilityChange(true)
        onDispose { currentOnVisibilityChange(false) }
    }
}
