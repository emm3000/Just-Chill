package com.emm.justchill.shell

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.feature.account.AccountsRoute
import com.emm.justchill.feature.account.AddAccountRoute
import com.emm.justchill.feature.account.accountEntries
import com.emm.justchill.feature.auth.AuthRoute
import com.emm.justchill.feature.auth.authEntries
import com.emm.justchill.feature.category.CategoriesListRoute
import com.emm.justchill.feature.category.CategoryRoute
import com.emm.justchill.feature.category.MovementToSave
import com.emm.justchill.feature.category.categoryEntries
import com.emm.justchill.feature.home.HomeRoute
import com.emm.justchill.feature.home.homeEntries
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.loan.loanEntries
import com.emm.justchill.feature.onboarding.onboardingEntries
import com.emm.justchill.feature.profile.BringCopyHost
import com.emm.justchill.feature.profile.ProfileRoute
import com.emm.justchill.feature.profile.profileEntries
import com.emm.justchill.feature.report.reportEntries
import com.emm.justchill.feature.transaction.AddTransactionRoute
import com.emm.justchill.feature.transaction.EditTransactionRoute
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.transactionEntries
import com.emm.justchill.feature.transaction.split.splitSpendEntries
import kotlinx.coroutines.flow.StateFlow

internal val HOME_ROUTE: HomeRoute = HomeRoute

internal fun EntryProviderScope<NavKey>.appEntryGraph(
    bindings: NavHostBindings,
    appVersion: String,
    isFirstLaunchSeen: StateFlow<Boolean>,
    onFirstLaunchSeen: () -> Unit,
) {
    onboardingEntries(
        bindings = bindings,
        home = HOME_ROUTE,
        isFirstLaunchSeen = isFirstLaunchSeen,
        onFirstLaunchSeen = onFirstLaunchSeen,
        onFirstSpend = { nav -> nav.push(AddTransactionRoute()) },
        bringCopyHost = { page -> BringCopyHost(bindings, page) },
    )
    authEntries(bindings)
    homeEntries(
        bindings = bindings,
        onOpenSettings = { nav -> nav.selectTab(ProfileRoute) },
        onOpenTransaction = { nav, transactionId -> nav.push(EditTransactionRoute(transactionId.value)) },
        onBringCopy = { nav -> nav.selectTab(ProfileRoute) },
    )
    accountEntries(bindings)
    loanEntries(bindings)
    categoryEntries(bindings)
    splitSpendEntries(bindings)
    transactionEntries(
        bindings = bindings,
        onAddNewAccount = { nav -> nav.pushToTopKeepingCaptures(AddAccountRoute) },
        onAddNewCategory = { nav, request -> nav.push(request.toRoute()) },
    )
    reportEntries(
        bindings = bindings,
        onOpenMovement = { nav, transactionId -> nav.push(EditTransactionRoute(transactionId)) },
    )
    profileEntries(
        bindings = bindings,
        appVersion = appVersion,
        onCategoriesClick = { nav -> nav.pushToTop(CategoriesListRoute) },
        onAccountsClick = { nav -> nav.selectTab(AccountsRoute) },
        onLoansClick = { nav -> nav.pushToTop(LoansRoute) },
        onSignInClick = { nav -> nav.push(AuthRoute) },
    )
}

private fun NewCategoryRequest.toRoute(): CategoryRoute = CategoryRoute(
    initialType = type,
    initialName = name,
    forMovement = MovementToSave(cents = amountToSave?.cents),
)
