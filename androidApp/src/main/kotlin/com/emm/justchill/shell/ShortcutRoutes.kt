package com.emm.justchill.shell

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.AppRoute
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
    val route: AppRoute = routeForShortcutAction(shortcut) ?: return
    if (route is AddTransactionRoute) openPad(route, nav, tabStacks, padType) else nav.pushToTopKeepingCaptures(route)
}

private fun openPad(
    route: AddTransactionRoute,
    nav: AppNavigator,
    tabStacks: TabBackStacks,
    padType: ResultSlot<TransactionType>,
) {
    val openPad: AddTransactionRoute? = tabStacks.currentStack.filterIsInstance<AddTransactionRoute>().lastOrNull()
    if (openPad == null) nav.push(route) else nav.pushToTop(openPad)
    if (tabStacks.currentRoute is AddTransactionRoute) route.preselectedType?.let(padType::post)
}
