package com.emm.justchill.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

fun EntryProviderScope<NavKey>.onboardingEntries(
    bindings: NavHostBindings,
    home: AppRoute,
    isFirstLaunchSeen: StateFlow<Boolean>,
    onFirstLaunchSeen: () -> Unit,
    onFirstSpend: (AppNavigator) -> Unit,
    bringCopyHost: @Composable (
        page: @Composable (isBringing: Boolean, onBringCopy: () -> Unit) -> Unit,
    ) -> Unit,
) {
    entry<WelcomeRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)

        bringCopyHost { isBringing: Boolean, onBringCopy: () -> Unit ->
            WelcomeScreen(
                isBringingCopy = isBringing,
                onFirstSpendClick = {
                    nav.replaceAll(home)
                    onFirstSpend(nav)
                    onFirstLaunchSeen()
                },
                onBringCopyClick = onBringCopy,
            )
            if (!isBringing) {
                OnceSeen(isFirstLaunchSeen) {
                    if (bindings.tabStacks.currentRoute == WelcomeRoute) nav.replaceAll(home)
                }
            }
        }
    }
}

@Composable
private fun OnceSeen(isFirstLaunchSeen: StateFlow<Boolean>, leave: () -> Unit) {
    val lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
    val currentLeave: () -> Unit by rememberUpdatedState(leave)

    LaunchedEffect(isFirstLaunchSeen, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            isFirstLaunchSeen.first { isSeen: Boolean -> isSeen }
            currentLeave()
        }
    }
}
