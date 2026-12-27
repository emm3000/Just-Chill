package com.emm.justchill.feature.auth

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator

fun EntryProviderScope<NavKey>.authEntries(bindings: NavHostBindings) {
    entry<AuthRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        AuthScreen(
            onBack = { nav.pop() },
            onOpenEmailApp = bindings.platform.onOpenEmailApp,
            showGoogleSignIn = bindings.platform.showGoogleSignIn,
        )
    }
}
