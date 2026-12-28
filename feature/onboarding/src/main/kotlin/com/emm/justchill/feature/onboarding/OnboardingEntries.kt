package com.emm.justchill.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator

fun EntryProviderScope<NavKey>.onboardingEntries(
    bindings: NavHostBindings,
    home: AppRoute,
    onFirstLaunchSeen: () -> Unit,
    onFirstSpend: (AppNavigator) -> Unit,
    bringCopyHost: @Composable (
        onCopyLand: () -> Unit,
        page: @Composable (isBringing: Boolean, onBringCopy: () -> Unit) -> Unit,
    ) -> Unit,
) {
    entry<WelcomeRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val leaveForHome: () -> Unit = {
            onFirstLaunchSeen()
            nav.replaceAll(home)
        }

        bringCopyHost(leaveForHome) { isBringing: Boolean, onBringCopy: () -> Unit ->
            WelcomeScreen(
                isBringingCopy = isBringing,
                onFirstSpendClick = {
                    leaveForHome()
                    onFirstSpend(nav)
                },
                onBringCopyClick = onBringCopy,
            )
        }
    }
}
