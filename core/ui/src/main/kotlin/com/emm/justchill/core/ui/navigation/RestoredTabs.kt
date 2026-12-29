package com.emm.justchill.core.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

internal fun NavBackStack<NavKey>.goToRootIfSavedForAnotherTab(tab: BottomBarRoute, home: BottomBarRoute) {
    val isRootedElsewhere: Boolean = tab != home && first() != tab
    val holdsAnotherTab: Boolean = any { route -> route is BottomBarRoute && route != tab }
    if (!isRootedElsewhere && !holdsAnotherTab) return
    clear()
    add(tab)
}

internal fun NavBackStack<NavKey>.keepOnlyTheFirstRoot(tab: BottomBarRoute) {
    while (lastIndexOf(tab) > 0) removeAt(lastIndexOf(tab))
}
