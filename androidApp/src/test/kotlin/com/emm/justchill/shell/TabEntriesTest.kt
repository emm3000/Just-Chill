package com.emm.justchill.shell

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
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

private class ProbeViewModel : ViewModel()

@RunWith(RobolectricTestRunner::class)
class TabEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val stacks: Map<BottomBarRoute, NavBackStack<NavKey>> = mapOf(
        HOME_ROUTE to NavBackStack(HOME_ROUTE),
        AccountsRoute to NavBackStack(AccountsRoute, LoansRoute),
        ProfileRoute to NavBackStack(ProfileRoute, LoansRoute),
    )

    private val shown: MutableList<ProbeViewModel> = mutableListOf()

    @Test
    fun `the same screen open in two tabs has a ViewModel in each`() {
        val selected: MutableState<BottomBarRoute> = mutableStateOf(AccountsRoute)
        val tabStacks = TabBackStacks(home = HOME_ROUTE, stacks = stacks, selectedTab = selected)
        composeRule.setContent {
            NavDisplay(entries = rememberTabEntries(tabStacks, ::probeEntry), onBack = {})
        }

        composeRule.waitForIdle()
        selected.value = HOME_ROUTE
        composeRule.waitForIdle()
        selected.value = ProfileRoute
        composeRule.waitForIdle()

        assertEquals(
            2,
            shown.distinct().size,
            "two tabs shared one store, so closing the screen in one kills the other",
        )
    }

    private fun probeEntry(route: NavKey): NavEntry<NavKey> = NavEntry(route) {
        if (route == LoansRoute) shown += viewModel { ProbeViewModel() }
    }
}
