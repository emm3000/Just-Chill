package com.emm.justchill.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.PageThatCanBeCovered
import com.emm.justchill.core.ui.navigation.TabBackStacks

@Composable
internal fun rememberTabEntries(
    tabStacks: TabBackStacks,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
    val entriesByTab: Map<BottomBarRoute, List<NavEntry<NavKey>>> = tabStacks.stacks.mapValues { [tab, backStack] ->
        key(tab) {
            rememberDecoratedNavEntries(
                backStack = backStack,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = { route ->
                    entryProvider(route).placedIn(TabPlace(tab, isRoot = route == tab)) { content ->
                        PageThatCanBeCovered(
                            isCovered = { tabStacks.isCovered(route, tab) },
                            shortcutsOpened = tabStacks::shortcutsOpened,
                            content = content,
                        )
                    }
                },
            )
        }
    }
    return tabStacks.homeThenSelectedTab.flatMap(entriesByTab::getValue)
}

internal data class TabPlace(val tab: BottomBarRoute, val isRoot: Boolean)

internal val Scene<NavKey>.tabPlace: TabPlace
    get() = entries.last().metadata.getValue(TAB_PLACE) as TabPlace

private const val TAB_PLACE: String = "tabPlace"

private fun TabBackStacks.isCovered(route: NavKey, tab: BottomBarRoute): Boolean =
    route in stacks.getValue(tab) && (tab != selectedTab || route != currentRoute)

private fun NavEntry<NavKey>.placedIn(
    place: TabPlace,
    page: @Composable (content: @Composable () -> Unit) -> Unit,
): NavEntry<NavKey> {
    val entry: NavEntry<NavKey> = this
    return NavEntry(
        key = place.tab,
        contentKey = contentKey,
        metadata = metadata + (TAB_PLACE to place),
        content = { page { entry.Content() } },
    )
}
