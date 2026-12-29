package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.KSerializer

@Stable
class TabBackStacks(
    val home: BottomBarRoute,
    val stacks: Map<BottomBarRoute, NavBackStack<NavKey>>,
    selectedTab: MutableState<BottomBarRoute>,
) {

    var selectedTab: BottomBarRoute by selectedTab
        internal set

    var shortcutsOpened: Int by mutableIntStateOf(0)
        private set

    val currentStack: NavBackStack<NavKey>
        get() = stacks.getValue(selectedTab)

    val currentRoute: NavKey
        get() = currentStack.last()

    val homeThenSelectedTab: List<BottomBarRoute>
        get() = listOf(home, selectedTab).distinct()

    private val _reselections: MutableSharedFlow<BottomBarRoute> = MutableSharedFlow(extraBufferCapacity = 1)
    val reselections: SharedFlow<BottomBarRoute> = _reselections.asSharedFlow()

    fun onShortcutOpened() {
        shortcutsOpened++
    }

    internal fun reselectCurrentTab() {
        _reselections.tryEmit(selectedTab)
    }
}

@Composable
fun rememberTabBackStacks(home: BottomBarRoute, tabs: List<BottomBarRoute>, firstRoute: NavKey): TabBackStacks {
    val selectedTab: MutableState<BottomBarRoute> = rememberSerializable(
        stateSerializer = RetiredRouteSerializer(SavedRouteSerializer(BottomBarRoute::class.java)) { home },
    ) {
        mutableStateOf(home)
    }
    val stacks: Map<BottomBarRoute, NavBackStack<NavKey>> = tabs.associateWith { tab ->
        rememberBackStackFrom(if (tab == home) firstRoute else tab)
    }
    return remember {
        stacks.forEach { [tab, stack] ->
            stack.goToRootIfSavedForAnotherTab(tab, home)
            stack.keepOnlyTheFirstRoot(tab)
        }
        TabBackStacks(home = home, stacks = stacks, selectedTab = selectedTab)
    }
}

private val savedBackStack: KSerializer<NavBackStack<NavKey>> =
    NavBackStackSerializer(SavedRouteSerializer(NavKey::class.java))

@Composable
private fun rememberBackStackFrom(root: NavKey): NavBackStack<NavKey> = rememberSerializable(
    serializer = RetiredRouteSerializer(savedBackStack) { NavBackStack(root) },
) {
    NavBackStack(root)
}
