package com.emm.justchill.feature.loan

import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings

internal fun NavHostBindings.popFrom(page: AppRoute, nav: AppNavigator): Boolean {
    if (tabStacks.currentRoute != page) return false
    nav.pop()
    return tabStacks.currentRoute != page
}
