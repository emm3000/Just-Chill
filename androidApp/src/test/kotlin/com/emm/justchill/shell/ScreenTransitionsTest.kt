package com.emm.justchill.shell

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.feature.account.AccountsRoute
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.profile.ProfileRoute
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ScreenTransitionsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val more: NavBackStack<NavKey> = NavBackStack(ProfileRoute)
    private val selected: MutableState<BottomBarRoute> = mutableStateOf(ProfileRoute)
    private val played: MutableList<ScreenTransition> = mutableListOf()

    @Test
    fun `a tab that kept a pushed screen opens as a tab change, not as a push`() {
        openTabs()

        change { selected.value = AccountsRoute }

        assertEquals(listOf(ScreenTransition.TabChange), played)
    }

    @Test
    fun `back from a tab to the home tab is a tab change`() {
        openTabs()

        change { selected.value = HOME_ROUTE }

        assertEquals(listOf(ScreenTransition.TabChange), played)
    }

    @Test
    fun `a screen opened over a tab is a push and closing it is a back`() {
        openTabs()

        change { more.add(LoansRoute) }
        change { more.removeAt(more.lastIndex) }

        assertEquals(listOf(ScreenTransition.Push, ScreenTransition.Back), played)
    }

    @Test
    fun `leaving a pushed screen for the home tab is a back`() {
        openTabs()
        change { more.add(LoansRoute) }
        played.clear()

        change {
            selected.value = HOME_ROUTE
            more.removeAt(more.lastIndex)
        }

        assertEquals(listOf(ScreenTransition.Back), played)
    }

    private fun openTabs() {
        val tabStacks = TabBackStacks(
            home = HOME_ROUTE,
            stacks = mapOf(
                HOME_ROUTE to NavBackStack(HOME_ROUTE),
                AccountsRoute to NavBackStack(AccountsRoute, LoansRoute),
                ProfileRoute to more,
            ),
            selectedTab = selected,
        )
        composeRule.setContent {
            NavDisplay(
                entries = rememberTabEntries(tabStacks) { route -> NavEntry(route) {} },
                transitionSpec = {
                    record(initialState, targetState, ::forwardFrom)
                    EnterTransition.None togetherWith ExitTransition.None
                },
                popTransitionSpec = {
                    record(initialState, targetState, ::backwardFrom)
                    EnterTransition.None togetherWith ExitTransition.None
                },
                onBack = {},
            )
        }
        composeRule.waitForIdle()
    }

    private fun record(
        left: Scene<NavKey>,
        shown: Scene<NavKey>,
        transitionOf: (Scene<NavKey>, Scene<NavKey>) -> ScreenTransition,
    ) {
        if (left.key == shown.key) return
        val transition: ScreenTransition = transitionOf(left, shown)
        if (played.lastOrNull() != transition) played += transition
    }

    private fun change(move: () -> Unit) {
        composeRule.runOnIdle(move)
        composeRule.waitForIdle()
    }
}
