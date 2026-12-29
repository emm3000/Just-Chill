package com.emm.justchill.core.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Test
import kotlin.test.assertEquals

private data class PlaceRoute(val name: String) : BottomBarRoute

private data class PageRoute(val name: String) : AppRoute

class RestoredTabsTest {

    private val home: BottomBarRoute = PlaceRoute("home")
    private val debts: BottomBarRoute = PlaceRoute("debts")
    private val form: AppRoute = PageRoute("form")

    @Test
    fun `a stack rooted in a former tab goes to its own root`() {
        assertEquals(listOf<NavKey>(debts), restored(debts, PageRoute("accounts"), form))
    }

    @Test
    fun `a stack with the root of another tab over it goes to its own root`() {
        assertEquals(listOf<NavKey>(home), restored(home, home, debts, form))
    }

    @Test
    fun `a stack of its own tab stays whole`() {
        assertEquals(listOf(debts, form), restored(debts, debts, form))
    }

    @Test
    fun `a form saved behind a second root of its tab comes back on top`() {
        assertEquals(listOf(debts, form), restored(debts, debts, form, debts))
    }

    @Test
    fun `the pages saved over a second root of their tab stay`() {
        val page: AppRoute = PageRoute("page")
        assertEquals(listOf(home, form, page), restored(home, home, form, home, page))
    }

    @Test
    fun `the first page of the app stays under the home tab`() {
        assertEquals(listOf<NavKey>(PageRoute("welcome")), restored(home, PageRoute("welcome")))
    }

    private fun restored(tab: BottomBarRoute, vararg saved: NavKey): List<NavKey> {
        val stack: NavBackStack<NavKey> = NavBackStack(*saved)
        stack.goToRootIfSavedForAnotherTab(tab, home)
        stack.keepOnlyTheFirstRoot(tab)
        return stack.toList()
    }
}
