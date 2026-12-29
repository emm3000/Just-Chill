package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private data object LedgerRoute : AppRoute

private data class CaptureFormRoute(val preselection: String? = null) : CaptureRoute

private data class CaptureDetailRoute(val id: String) : CaptureRoute

private data class PickerRoute(val propagates: Boolean = false) : AppRoute

private data object SignInRoute : AppRoute

private data object ListRoute : AppRoute

private data object DeepRoute : AppRoute

private data class DeepDetailRoute(val key: String) : AppRoute

private data class TabRoute(val name: String) : BottomBarRoute

class AppNavigatorTest {

    private val root: BottomBarRoute = TabRoute("list")
    private val reportTab: BottomBarRoute = TabRoute("report")
    private val accountsTab: BottomBarRoute = TabRoute("accounts")
    private val backStack: NavBackStack<NavKey> = NavBackStack(root)
    private val reportStack: NavBackStack<NavKey> = NavBackStack(reportTab)
    private val accountsStack: NavBackStack<NavKey> = NavBackStack(accountsTab)
    private val tabStacks = TabBackStacks(
        home = root,
        stacks = mapOf(root to backStack, reportTab to reportStack, accountsTab to accountsStack),
        selectedTab = mutableStateOf(root),
    )
    private var ready: Boolean = true
    private val navigator = AppNavigator(tabStacks = tabStacks, isReady = { ready })

    @Test
    fun `starting over at home closes the pages of the tab it leaves`() {
        navigator.selectTab(reportTab)
        navigator.push(ListRoute)
        navigator.push(DeepRoute)

        navigator.startOverAtHome()

        assertEquals(root, tabStacks.selectedTab)
        assertEquals(listOf<NavKey>(reportTab), reportStack.toList())
        assertEquals(listOf<NavKey>(root), backStack.toList())
    }

    @Test
    fun `starting over at home takes the place of a first page that is not the home`() {
        navigator.replaceAll(SignInRoute)
        navigator.push(ListRoute)

        navigator.startOverAtHome()

        assertEquals(listOf<NavKey>(root), backStack.toList())
    }

    @Test
    fun `starting over at home waits for a page that is ready`() {
        navigator.push(ListRoute)
        ready = false

        navigator.startOverAtHome()

        assertEquals(listOf(root, ListRoute), backStack.toList())
    }

    @Test
    fun `opening a tab from outside leaves the pages that were over it`() {
        reportStack.addAll(listOf(DeepRoute, DeepDetailRoute("ana")))

        navigator.openTabKeepingCaptures(reportTab)

        assertEquals(reportTab, tabStacks.selectedTab)
        assertEquals(listOf<NavKey>(reportTab), reportStack.toList())
    }

    @Test
    fun `opening a tab from outside keeps the form open in it behind its root`() {
        reportStack.addAll(listOf(DeepRoute, CaptureFormRoute(), PickerRoute()))

        navigator.openTabKeepingCaptures(reportTab)

        assertEquals(listOf<NavKey>(reportTab, CaptureFormRoute(), reportTab), reportStack.toList())
    }

    @Test
    fun `opening a tab from outside twice adds nothing`() {
        reportStack.add(CaptureFormRoute())
        navigator.openTabKeepingCaptures(reportTab)

        navigator.openTabKeepingCaptures(reportTab)

        assertEquals(listOf<NavKey>(reportTab, CaptureFormRoute(), reportTab), reportStack.toList())
    }

    @Test
    fun `opening a tab from outside leaves the form of the tab it left`() {
        backStack.add(CaptureFormRoute())

        navigator.openTabKeepingCaptures(reportTab)

        assertEquals(listOf<NavKey>(root, CaptureFormRoute()), backStack.toList())
    }

    @Test
    fun `returning to a form selects its tab without the pages over it`() {
        backStack.addAll(listOf(CaptureFormRoute(), PickerRoute()))
        tabStacks.selectedTab = reportTab

        navigator.returnToCapture(root) { true }

        assertEquals(root, tabStacks.selectedTab)
        assertEquals(listOf<NavKey>(root, CaptureFormRoute()), backStack.toList())
    }

    @Test
    fun `push puts the route on top`() {
        navigator.push(CaptureFormRoute())

        assertEquals(listOf<NavKey>(root, CaptureFormRoute()), backStack.toList())
    }

    @Test
    fun `push ignores a second tap on the route already on top`() {
        navigator.push(CaptureFormRoute())
        navigator.push(CaptureFormRoute())

        assertEquals(
            listOf<NavKey>(root, CaptureFormRoute()),
            backStack.toList(),
            "a double-tapped add button pushed the same key twice: nav3 renders one entry, back needs two presses",
        )
    }

    @Test
    fun `push says whether its route opened`() {
        assertTrue(navigator.push(CaptureFormRoute()))
        assertFalse(navigator.push(CaptureFormRoute()))

        ready = false
        assertFalse(navigator.push(PickerRoute()))
    }

    @Test
    fun `push adds a route that differs from the top only by value`() {
        navigator.push(CaptureDetailRoute("tx-1"))
        navigator.push(CaptureDetailRoute("tx-2"))

        assertEquals(
            listOf<NavKey>(root, CaptureDetailRoute("tx-1"), CaptureDetailRoute("tx-2")),
            backStack.toList(),
            "the duplicate guard is by value: two different transactions are two legitimate entries",
        )
    }

    @Test
    fun `push refuses a route already deeper in the stack`() {
        navigator.push(CaptureFormRoute())
        navigator.push(PickerRoute())
        val frozen: List<NavKey> = backStack.toList()

        navigator.push(CaptureFormRoute())

        assertEquals(
            frozen,
            backStack.toList(),
            "two entries with the same contentKey share a ViewModelStore and a SaveableStateHolder slot, " +
                "so the second screen opens holding the first one's state — distance down the stack changes nothing",
        )
    }

    @Test
    fun `push refuses a sign-in screen when one is already in the stack`() {
        navigator.push(SignInRoute)
        navigator.push(CaptureFormRoute())
        val frozen: List<NavKey> = backStack.toList()

        navigator.push(SignInRoute)

        assertEquals(frozen, backStack.toList(), "a second sign-in screen was stacked on the first")
    }

    @Test
    fun `no operation touches the stack while the scene is mid transition`() {
        navigator.push(CaptureFormRoute())
        navigator.push(PickerRoute(propagates = true))
        val frozen: List<NavKey> = backStack.toList()

        ready = false

        navigator.push(LedgerRoute)
        assertEquals(frozen, backStack.toList(), "push ran mid-transition")
        navigator.pop()
        assertEquals(frozen, backStack.toList(), "pop ran mid-transition")
        navigator.replaceAll(LedgerRoute)
        assertEquals(frozen, backStack.toList(), "replaceAll ran mid-transition")
        assertNull(navigator.popToCapture(), "popToCapture claimed a landing it did not make")
        assertEquals(frozen, backStack.toList(), "popToCapture ran mid-transition")
        navigator.pushToTop(DeepRoute)
        assertEquals(frozen, backStack.toList(), "pushToTop ran mid-transition")
        assertFalse(navigator.popToHome(), "popToHome claimed an exit it did not make")
        assertEquals(frozen, backStack.toList(), "popToHome ran mid-transition")

        ready = true
        navigator.popToHome()
        ready = false
        navigator.selectTab(accountsTab)
        assertEquals(root, tabStacks.selectedTab, "selectTab ran mid-transition")
        navigator.openTabKeepingCaptures(accountsTab)
        assertEquals(root, tabStacks.selectedTab, "openTabKeepingCaptures ran mid-transition")
        reportStack.add(CaptureFormRoute())
        navigator.returnToCapture(reportTab) { true }
        assertEquals(root, tabStacks.selectedTab, "returnToCapture ran mid-transition")
    }

    @Test
    fun `pop removes the top entry`() {
        navigator.push(CaptureFormRoute())

        navigator.pop()

        assertEquals(listOf<NavKey>(root), backStack.toList())
    }

    @Test
    fun `replaceAll drops everything below the new root`() {
        navigator.push(CaptureFormRoute())
        navigator.push(PickerRoute())

        navigator.replaceAll(LedgerRoute)

        assertEquals(listOf<NavKey>(LedgerRoute), backStack.toList())
    }

    @Test
    fun `popToCapture truncates back down to the capture screen`() {
        navigator.push(CaptureFormRoute())
        navigator.push(PickerRoute(propagates = true))

        val landed: CaptureRoute? = navigator.popToCapture()

        assertEquals(CaptureFormRoute(), landed)
        assertEquals(listOf<NavKey>(root, CaptureFormRoute()), backStack.toList())
    }

    @Test
    fun `popToCapture returns to the nearest marked form, not to one buried under a list`() {
        navigator.push(CaptureDetailRoute("buried"))
        navigator.push(ListRoute)
        navigator.push(CaptureFormRoute())
        navigator.push(PickerRoute(propagates = true))

        navigator.popToCapture()

        assertEquals(
            listOf<NavKey>(root, CaptureDetailRoute("buried"), ListRoute, CaptureFormRoute()),
            backStack.toList(),
            "an unmarked form would have let the picker's return walk down to the buried capture",
        )
    }

    @Test
    fun `popToCapture leaves the stack untouched when no capture screen is on it`() {
        navigator.push(ListRoute)
        navigator.push(PickerRoute())
        val frozen: List<NavKey> = backStack.toList()

        assertNull(navigator.popToCapture())

        assertEquals(frozen, backStack.toList(), "with no capture screen to reach, the stack was drained empty")
    }

    @Test
    fun `pushToTop reveals a buried route equal to the target, dropping only what sits above it`() {
        navigator.push(DeepRoute)
        navigator.push(DeepDetailRoute("carlos"))

        navigator.pushToTop(DeepRoute)

        assertEquals(
            listOf<NavKey>(root, DeepRoute),
            backStack.toList(),
            "push's contains guard leaves a buried route buried; a shortcut must still land on it",
        )
    }

    @Test
    fun `pushToTop is a no-op when the target is already on top`() {
        navigator.push(DeepRoute)
        val frozen: List<NavKey> = backStack.toList()

        navigator.pushToTop(DeepRoute)

        assertEquals(frozen, backStack.toList())
    }

    @Test
    fun `pushToTop pushes the route when it is nowhere in the stack`() {
        navigator.pushToTop(DeepRoute)

        assertEquals(listOf<NavKey>(root, DeepRoute), backStack.toList())
    }

    @Test
    fun `pushToTop replaces a buried route of the same type but a different value`() {
        navigator.push(CaptureFormRoute(preselection = "account-1"))
        navigator.push(PickerRoute())

        navigator.pushToTop(CaptureFormRoute(preselection = "account-2"))

        assertEquals(
            listOf<NavKey>(root, CaptureFormRoute(preselection = "account-2")),
            backStack.toList(),
            "a different combo replaces the stale one instead of stacking a second CaptureFormRoute",
        )
    }

    @Test
    fun `pushToTopKeepingCaptures leaves a form opened over the route behind it`() {
        val typedForm = CaptureFormRoute(preselection = "account-1")
        navigator.push(DeepRoute)
        navigator.push(typedForm)
        navigator.push(PickerRoute())

        val hasMoved: Boolean = navigator.pushToTopKeepingCaptures(DeepRoute)

        assertTrue(hasMoved)
        assertEquals(listOf<NavKey>(root, typedForm, DeepRoute), backStack.toList())
    }

    @Test
    fun `pushToTopKeepingCaptures keeps the order of two forms`() {
        navigator.push(DeepRoute)
        navigator.push(CaptureDetailRoute("tx-1"))
        navigator.push(CaptureFormRoute())

        navigator.pushToTopKeepingCaptures(DeepRoute)

        assertEquals(
            listOf<NavKey>(root, CaptureDetailRoute("tx-1"), CaptureFormRoute(), DeepRoute),
            backStack.toList(),
        )
    }

    @Test
    fun `pushToTopKeepingCaptures pushes a new route over an open form`() {
        navigator.push(CaptureFormRoute())

        navigator.pushToTopKeepingCaptures(DeepRoute)

        assertEquals(listOf<NavKey>(root, CaptureFormRoute(), DeepRoute), backStack.toList())
    }

    @Test
    fun `pushToTopKeepingCaptures drops what is over the route when no form is`() {
        navigator.push(DeepRoute)
        navigator.push(PickerRoute())

        navigator.pushToTopKeepingCaptures(DeepRoute)

        assertEquals(listOf<NavKey>(root, DeepRoute), backStack.toList())
    }

    @Test
    fun `pushToTopKeepingCaptures moves nothing until the page is ready`() {
        navigator.push(DeepRoute)
        navigator.push(CaptureFormRoute())
        ready = false

        val hasMoved: Boolean = navigator.pushToTopKeepingCaptures(DeepRoute)

        assertFalse(hasMoved)
        assertEquals(listOf<NavKey>(root, DeepRoute, CaptureFormRoute()), backStack.toList())
    }

    @Test
    fun `back from the home tab's root changes nothing`() {
        navigator.pop()

        assertEquals(root, tabStacks.selectedTab)
        assertEquals(
            listOf<NavKey>(root),
            backStack.toList(),
            "NavDisplay opens with require(entries.isNotEmpty()); an empty home stack is a crash, not an exit",
        )
    }

    @Test
    fun `back from another tab's root returns to the home tab`() {
        navigator.selectTab(reportTab)

        navigator.pop()

        assertEquals(root, tabStacks.selectedTab)
        assertEquals(listOf<NavKey>(reportTab), reportStack.toList(), "the tab left behind lost its root")
    }

    @Test
    fun `selecting a tab leaves every stack as it was`() {
        reportStack.add(DeepRoute)

        navigator.selectTab(reportTab)

        assertEquals(DeepRoute, tabStacks.currentRoute)
        assertEquals(listOf<NavKey>(root), backStack.toList())
        assertEquals(listOf<NavKey>(accountsTab), accountsStack.toList())
    }

    @Test
    fun `no tab can be selected from under a pushed screen`() {
        navigator.push(CaptureFormRoute())

        navigator.selectTab(reportTab)

        assertEquals(
            root,
            tabStacks.selectedTab,
            "a tab tapped in the frame the pad opens would leave that pad buried in the tab it opened from",
        )
    }

    @Test
    fun `selecting the active tab announces it and moves nothing`() = runTest {
        val announced: MutableList<BottomBarRoute> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            tabStacks.reselections.toList(announced)
        }

        navigator.selectTab(reportTab)
        navigator.selectTab(reportTab)

        assertEquals(listOf(reportTab), announced)
        assertEquals(reportTab, tabStacks.selectedTab)
    }

    @Test
    fun `popToHome drops the screen it leaves and keeps what sat below it`() {
        navigator.selectTab(reportTab)
        navigator.push(DeepRoute)
        navigator.push(CaptureFormRoute())

        assertTrue(navigator.popToHome())

        assertEquals(root, tabStacks.currentRoute)
        assertEquals(listOf<NavKey>(reportTab, DeepRoute), reportStack.toList())
    }

    @Test
    fun `popToHome from the home tab lands on its root, not on the screen below`() {
        navigator.push(CaptureDetailRoute("tx-1"))
        navigator.push(CaptureFormRoute())

        navigator.popToHome()

        assertEquals(listOf<NavKey>(root), backStack.toList())
    }

    @Test
    fun `popToHome from another tab keeps the forms left over Inicio behind its root`() {
        backStack.addAll(listOf(DeepRoute, CaptureDetailRoute("tx-1"), CaptureFormRoute(), PickerRoute()))
        tabStacks.selectedTab = reportTab
        navigator.push(CaptureDetailRoute("tx-2"))

        navigator.popToHome()

        assertEquals(root, tabStacks.currentRoute)
        assertEquals(listOf<NavKey>(root, CaptureDetailRoute("tx-1"), CaptureFormRoute(), root), backStack.toList())
    }

    @Test
    fun `popToHome from the home tab leaves the form open in another tab`() {
        reportStack.addAll(listOf(CaptureDetailRoute("debt"), reportTab))
        navigator.push(CaptureFormRoute())

        navigator.popToHome()

        assertEquals(listOf<NavKey>(reportTab, CaptureDetailRoute("debt"), reportTab), reportStack.toList())
    }

    @Test
    fun `popToHome from the home tab keeps the forms behind its root`() {
        backStack.addAll(listOf(CaptureFormRoute(), root, DeepRoute, CaptureDetailRoute("tx-1")))

        navigator.popToHome()

        assertEquals(listOf<NavKey>(root, CaptureFormRoute(), root), backStack.toList())
    }

    @Test
    fun `returning to a form behind the root keeps the other forms behind it`() {
        backStack.addAll(listOf(CaptureFormRoute(), CaptureDetailRoute("tx-1"), root))

        navigator.returnToCapture(root) { capture -> capture is CaptureFormRoute }

        assertEquals(
            listOf<NavKey>(root, CaptureDetailRoute("tx-1"), root, CaptureFormRoute()),
            backStack.toList(),
        )
    }

    @Test
    fun `returning to one of two forms of the same kind keeps the other`() {
        backStack.addAll(listOf(CaptureDetailRoute("tx-1"), CaptureDetailRoute("tx-2"), root))

        navigator.returnToCapture(root) { capture -> capture == CaptureDetailRoute("tx-1") }

        assertEquals(
            listOf<NavKey>(root, CaptureDetailRoute("tx-2"), root, CaptureDetailRoute("tx-1")),
            backStack.toList(),
        )
    }

    @Test
    fun `returning to the only form behind the root leaves one root under it`() {
        backStack.addAll(listOf(CaptureFormRoute(), root))

        navigator.returnToCapture(root) { true }

        assertEquals(listOf<NavKey>(root, CaptureFormRoute()), backStack.toList())
    }

    @Test
    fun `a pad reached with back from Inicio leaves the movement behind it when it is saved`() {
        backStack.addAll(listOf(CaptureDetailRoute("tx-1"), CaptureFormRoute(), root))
        navigator.pop()

        navigator.popToHome()

        assertEquals(listOf<NavKey>(root, CaptureDetailRoute("tx-1"), root), backStack.toList())
    }

    @Test
    fun `a movement reached with back from Inicio leaves the pad behind it when it is saved`() {
        backStack.addAll(listOf(CaptureFormRoute(), CaptureDetailRoute("tx-1"), root))
        navigator.pop()

        navigator.popToHome()

        assertEquals(listOf<NavKey>(root, CaptureFormRoute(), root), backStack.toList())
    }

    @Test
    fun `back from the root shows the last form left behind it`() {
        backStack.addAll(listOf(CaptureDetailRoute("tx-1"), CaptureFormRoute(), root))

        navigator.pop()

        assertEquals(CaptureFormRoute(), tabStacks.currentRoute)
    }
}
