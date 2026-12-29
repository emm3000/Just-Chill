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
class AppNavigator internal constructor(private val tabStacks: TabBackStacks, private val isReady: () -> Boolean) {

    private val backStack: NavBackStack<NavKey>
        get() = tabStacks.currentStack

    @IgnorableReturnValue
    fun push(route: AppRoute): Boolean = isReady() && !backStack.contains(route) && backStack.add(route)

    fun pop() {
        if (!isReady()) return
        if (backStack.size == 1) {
            tabStacks.selectedTab = tabStacks.home
            return
        }
        val left: NavKey? = backStack.removeLastOrNull()
        val uncovered: NavKey = backStack.last()
        if (left == tabStacks.selectedTab && uncovered is CaptureRoute) {
            backStack.bringOverTheRoot(uncovered, tabStacks.selectedTab)
        }
    }

    fun popToHome(): Boolean {
        if (!isReady()) return false
        val isLeavingHome: Boolean = tabStacks.selectedTab == tabStacks.home
        if (backStack.size > 1) backStack.removeLastOrNull()
        tabStacks.selectedTab = tabStacks.home
        when {
            isLeavingHome -> backStack.closeWhatIsOverTheRoot(tabStacks.home)
            backStack.last() != tabStacks.home -> backStack.returnToRootOverCaptures(tabStacks.home)
        }
        return true
    }

    fun replaceAll(route: AppRoute) {
        if (!isReady()) return
        backStack.clear()
        backStack.add(route)
    }

    fun startOverAtHome() {
        if (!isReady()) return
        while (backStack.size > 1) backStack.removeLastOrNull()
        tabStacks.selectedTab = tabStacks.home
        if (backStack.toList() == listOf(tabStacks.home)) return
        backStack.clear()
        backStack.add(tabStacks.home)
    }

    fun selectTab(tab: BottomBarRoute) {
        if (!isReady() || tabStacks.currentRoute !is BottomBarRoute) return
        if (tab == tabStacks.selectedTab) tabStacks.reselectCurrentTab() else tabStacks.selectedTab = tab
    }

    fun openTabKeepingCaptures(tab: BottomBarRoute) {
        if (!isReady()) return
        tabStacks.selectedTab = tab
        if (backStack.last() != tab) backStack.returnToRootOverCaptures(tab)
    }

    fun returnToCapture(tab: BottomBarRoute, isWanted: (CaptureRoute) -> Boolean) {
        if (!isReady()) return
        val captures: List<CaptureRoute> = tabStacks.stacks.getValue(tab).filterIsInstance<CaptureRoute>()
        val capture: CaptureRoute = captures.lastOrNull(isWanted) ?: return
        tabStacks.selectedTab = tab
        if (backStack.lastIndexOf(capture) < backStack.lastIndexOf(tab)) {
            backStack.bringOverTheRoot(capture, tab)
        } else {
            while (backStack.last() != capture) backStack.removeLastOrNull()
        }
    }

    fun popToCapture(): CaptureRoute? {
        if (!isReady()) return null
        val capture: CaptureRoute? = backStack.filterIsInstance<CaptureRoute>().lastOrNull()
        while (capture != null && backStack.last() != capture) backStack.removeLastOrNull()
        return capture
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

    @IgnorableReturnValue
    fun pushToTopKeepingCaptures(route: AppRoute): Boolean {
        if (!isReady()) return false
        val target: Int = backStack.lastIndexOf(route)
        val captures: List<NavKey> = backStack.drop(target + 1).filterIsInstance<CaptureRoute>()
        if (target < 0 || captures.isEmpty()) {
            pushToTop(route)
        } else {
            while (backStack.lastIndex >= target) backStack.removeLastOrNull()
            backStack.addAll(captures)
            backStack.add(route)
        }
        return true
    }
}

private fun NavBackStack<NavKey>.closeWhatIsOverTheRoot(root: BottomBarRoute) {
    val lastRoot: Int = lastIndexOf(root).coerceAtLeast(0)
    while (lastIndex > lastRoot) removeLastOrNull()
}

private fun NavBackStack<NavKey>.bringOverTheRoot(capture: CaptureRoute, root: BottomBarRoute) {
    remove(capture)
    returnToRootOverCaptures(root)
    add(capture)
}

private fun NavBackStack<NavKey>.returnToRootOverCaptures(root: BottomBarRoute) {
    val captures: List<NavKey> = filterIsInstance<CaptureRoute>()
    while (size > 1) removeLastOrNull()
    if (captures.isEmpty()) return
    addAll(captures)
    add(root)
}

@Composable
fun rememberAppNavigator(tabStacks: TabBackStacks): AppNavigator {
    val lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
    return remember(tabStacks, lifecycleOwner) {
        AppNavigator(
            tabStacks = tabStacks,
            isReady = { lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) },
        )
    }
}
