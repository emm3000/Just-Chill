package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

@Stable
class AppNavigator internal constructor(
    private val backStack: NavBackStack<NavKey>,
    private val isReady: () -> Boolean,
) {

    fun push(route: AppRoute) {
        if (!isReady()) return
        if (backStack.contains(route)) return
        backStack.add(route)
    }

    fun pop() {
        if (!isReady()) return
        if (backStack.size <= 1) return
        backStack.removeLastOrNull()
    }

    fun replaceAll(route: AppRoute) {
        if (!isReady()) return
        backStack.clear()
        backStack.add(route)
    }

    fun selectTab(tab: BottomBarRoute) {
        if (!isReady() || backStack.lastOrNull() == tab) return
        while (backStack.size > 1) backStack.removeLastOrNull()
        if (backStack.first() != tab) backStack.add(tab)
    }

    fun popToCapture() {
        if (!isReady()) return
        val target: Int = backStack.indexOfLast { it is CaptureRoute }
        if (target < 0) return
        while (backStack.lastIndex > target) backStack.removeLastOrNull()
    }

    fun pushToTop(route: AppRoute) {
        if (!isReady() || backStack.lastOrNull() == route) return
        val target: Int = backStack.indexOfLast { it::class == route::class }
        if (target < 0) {
            backStack.add(route)
            return
        }
        while (backStack.lastIndex > target) backStack.removeLastOrNull()
        if (backStack[target] != route) {
            backStack.removeLastOrNull()
            backStack.add(route)
        }
    }
}

// Call it inside an `entry`: above `NavDisplay` the owner is the always-RESUMED Activity and `isReady` never refuses.
@Composable
fun rememberAppNavigator(backStack: NavBackStack<NavKey>): AppNavigator {
    val lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
    return remember(backStack, lifecycleOwner) {
        AppNavigator(
            backStack = backStack,
            isReady = { lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) },
        )
    }
}
