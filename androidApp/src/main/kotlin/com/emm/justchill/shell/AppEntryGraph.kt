package com.emm.justchill.shell

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.feature.account.AddAccountRoute
import com.emm.justchill.feature.account.accountEntries
import com.emm.justchill.feature.auth.AuthRoute
import com.emm.justchill.feature.auth.authEntries
import com.emm.justchill.feature.category.CategoriesListRoute
import com.emm.justchill.feature.category.CategoryRoute
import com.emm.justchill.feature.category.categoryEntries
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.loan.loanEntries
import com.emm.justchill.feature.onboarding.ManifestoRoute
import com.emm.justchill.feature.onboarding.onboardingEntries
import com.emm.justchill.feature.profile.profileEntries
import com.emm.justchill.feature.report.reportEntries
import com.emm.justchill.feature.transaction.AddTransactionRoute
import com.emm.justchill.feature.transaction.SeeTransactionRoute
import com.emm.justchill.feature.transaction.capture.transactionEntries
import com.emm.justchill.feature.transaction.list.seeTransactionsEntries
import com.emm.justchill.feature.transaction.split.splitSpendEntries

internal val HOME_ROUTE: SeeTransactionRoute = SeeTransactionRoute

internal fun EntryProviderScope<NavKey>.appEntryGraph(
    bindings: NavHostBindings,
    appVersion: String,
    commitHash: String,
    onFirstLaunchSeen: () -> Unit,
) {
    onboardingEntries(bindings, home = HOME_ROUTE, onFirstLaunchSeen = onFirstLaunchSeen)
    authEntries(bindings)
    seeTransactionsEntries(bindings)
    accountEntries(
        bindings = bindings,
        onOpenLoans = { nav -> nav.pushToTop(LoansRoute) },
    )
    loanEntries(bindings)
    categoryEntries(bindings)
    splitSpendEntries(bindings)
    transactionEntries(
        bindings = bindings,
        onAddNewAccount = { nav -> nav.push(AddAccountRoute) },
        onAddNewCategory = { nav, categoryType ->
            nav.push(CategoryRoute(initialType = categoryType, propagateToTransaction = true))
        },
    )
    reportEntries(
        bindings = bindings,
        onAddTransaction = { nav -> nav.push(AddTransactionRoute()) },
    )
    profileEntries(
        bindings = bindings,
        appVersion = appVersion,
        commitHash = commitHash,
        onCategoriesClick = { nav -> nav.pushToTop(CategoriesListRoute) },
        onLoansClick = { nav -> nav.pushToTop(LoansRoute) },
        onAboutClick = { nav -> nav.push(ManifestoRoute(isRevisit = true)) },
        onSignInClick = { nav -> nav.push(AuthRoute) },
    )
}
