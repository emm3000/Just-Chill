package com.emm.justchill.shell

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.transaction.AddTransactionRoute

const val ACTION_OPEN_LOANS: String = "com.emm.justchill.action.OPEN_LOANS"
const val ACTION_ADD_TRANSACTION: String = "com.emm.justchill.action.ADD_TRANSACTION"
const val EXTRA_TYPE: String = "com.emm.justchill.extra.TYPE"

data class ShortcutIntent(val action: String? = null, val type: String? = null)

internal fun routeForShortcutAction(shortcut: ShortcutIntent): AppRoute? = when (shortcut.action) {
    ACTION_OPEN_LOANS -> LoansRoute
    ACTION_ADD_TRANSACTION -> addTransactionRouteFor(shortcut.type)
    else -> null
}

private fun addTransactionRouteFor(type: String?): AddTransactionRoute =
    AddTransactionRoute(preselectedType = TransactionType.entries.find { it.name == type })

internal fun openShortcut(
    shortcut: ShortcutIntent,
    nav: AppNavigator,
    tabStacks: TabBackStacks,
    padType: ResultSlot<TransactionType>,
) {
    tabStacks.onShortcutOpened()
    when (val route: AppRoute? = routeForShortcutAction(shortcut)) {
        null -> Unit
        is AddTransactionRoute -> openPadOfType(route, nav, tabStacks, padType)
        is BottomBarRoute -> nav.openTab(route)
    }
}

internal fun openPad(nav: AppNavigator, tabStacks: TabBackStacks, route: AddTransactionRoute = AddTransactionRoute()) {
    val tab: BottomBarRoute? = tabStacks.tabWithAnOpenPad()
    if (tab == null) nav.push(route) else nav.openTab(tab)
}

private fun TabBackStacks.tabWithAnOpenPad(): BottomBarRoute? =
    (listOf(selectedTab) + stacks.keys).find { tab -> hasAnOpenPad(tab) }

private fun TabBackStacks.hasAnOpenPad(tab: BottomBarRoute): Boolean =
    stacks.getValue(tab).any { page -> page is AddTransactionRoute }

private fun openPadOfType(
    route: AddTransactionRoute,
    nav: AppNavigator,
    tabStacks: TabBackStacks,
    padType: ResultSlot<TransactionType>,
) {
    openPad(nav, tabStacks, route)
    // A page that is not resumed refuses to open a pad, and a type posted then would wait
    // for the next pad and open it on the wrong type.
    if (tabStacks.hasAnOpenPad(tabStacks.selectedTab)) route.preselectedType?.let(padType::post)
}
