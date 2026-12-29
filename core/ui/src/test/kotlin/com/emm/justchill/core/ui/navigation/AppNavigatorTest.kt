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

private data class CaptureFormRoute(val preselection: String? = null) : FormAwaitingResultRoute

private data class CaptureDetailRoute(val id: String) : FormAwaitingResultRoute

private data object EditPageRoute : FormRoute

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
    fun `opening a tab from outside shows it as it was left`() {
        reportStack.addAll(listOf(DeepRoute, CaptureFormRoute(), PickerRoute()))

        navigator.openTab(reportTab)

        assertEquals(reportTab, tabStacks.selectedTab)
        assertEquals(listOf<NavKey>(reportTab, DeepRoute, CaptureFormRoute(), PickerRoute()), reportStack.toList())
    }

    @Test
    fun `opening a tab from outside leaves the form of the tab it left`() {
        backStack.add(CaptureFormRoute())

        navigator.openTab(reportTab)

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
        assertNull(navigator.popToFormAwaitingResult(), "popToFormAwaitingResult claimed a landing it did not make")
        assertEquals(frozen, backStack.toList(), "popToFormAwaitingResult ran mid-transition")
        navigator.replaceTop(DeepRoute)
        assertEquals(frozen, backStack.toList(), "replaceTop ran mid-transition")
        assertFalse(navigator.popToHome(), "popToHome claimed an exit it did not make")
        assertEquals(frozen, backStack.toList(), "popToHome ran mid-transition")

        ready = true
        navigator.popToHome()
        ready = false
        navigator.selectTab(accountsTab)
        assertEquals(root, tabStacks.selectedTab, "selectTab ran mid-transition")
        navigator.openTab(accountsTab)
        assertEquals(root, tabStacks.selectedTab, "openTab ran mid-transition")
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
    fun `popToFormAwaitingResult truncates back down to the form that awaits the result`() {
        navigator.push(CaptureFormRoute())
        navigator.push(PickerRoute(propagates = true))

        val landed: FormAwaitingResultRoute? = navigator.popToFormAwaitingResult()

        assertEquals(CaptureFormRoute(), landed)
        assertEquals(listOf<NavKey>(root, CaptureFormRoute()), backStack.toList())
    }

    @Test
    fun `popToFormAwaitingResult returns to the nearest marked form, not to one buried under a list`() {
        navigator.push(CaptureDetailRoute("buried"))
        navigator.push(ListRoute)
        navigator.push(CaptureFormRoute())
        navigator.push(PickerRoute(propagates = true))

        navigator.popToFormAwaitingResult()

        assertEquals(
            listOf<NavKey>(root, CaptureDetailRoute("buried"), ListRoute, CaptureFormRoute()),
            backStack.toList(),
            "an unmarked form would have let the picker's return walk down to the buried form",
        )
    }

    @Test
    fun `popToFormAwaitingResult leaves the stack untouched when no form on it awaits a result`() {
        navigator.push(ListRoute)
        navigator.push(PickerRoute())
        val frozen: List<NavKey> = backStack.toList()

        assertNull(navigator.popToFormAwaitingResult())

        assertEquals(frozen, backStack.toList(), "with no form awaiting a result, the stack was drained empty")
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
    fun `popToHome from the home tab closes the pages under the screen it leaves`() {
        navigator.push(ListRoute)
        navigator.push(CaptureFormRoute())

        navigator.popToHome()

        assertEquals(listOf<NavKey>(root), backStack.toList())
    }

    @Test
    fun `popToHome from the home tab lands on the form left open under the screen it leaves`() {
        navigator.push(ListRoute)
        navigator.push(CaptureDetailRoute("tx-1"))
        navigator.push(DeepRoute)
        navigator.push(CaptureFormRoute())

        navigator.popToHome()

        assertEquals(listOf<NavKey>(root, ListRoute, CaptureDetailRoute("tx-1")), backStack.toList())
    }

    @Test
    fun `popToHome lands on an edit page that no created category comes back to`() {
        navigator.push(EditPageRoute)
        navigator.push(CaptureFormRoute())

        navigator.popToHome()

        assertEquals(listOf<NavKey>(root, EditPageRoute), backStack.toList())
    }

    @Test
    fun `replaceTop takes the place of the page on top`() {
        navigator.push(DeepRoute)
        navigator.push(DeepDetailRoute("ana"))

        navigator.replaceTop(DeepDetailRoute("carlos"))

        assertEquals(listOf<NavKey>(root, DeepRoute, DeepDetailRoute("carlos")), backStack.toList())
    }

    @Test
    fun `popToHome from another tab lands on the form left over Inicio`() {
        backStack.addAll(listOf(CaptureDetailRoute("tx-1"), PickerRoute()))
        tabStacks.selectedTab = reportTab
        navigator.push(CaptureDetailRoute("tx-2"))

        navigator.popToHome()

        assertEquals(root, tabStacks.selectedTab)
        assertEquals(listOf<NavKey>(root, CaptureDetailRoute("tx-1")), backStack.toList())
        assertEquals(listOf<NavKey>(reportTab), reportStack.toList())
    }

    @Test
    fun `popToHome from the home tab leaves the form open in another tab`() {
        reportStack.add(CaptureDetailRoute("debt"))
        navigator.push(CaptureFormRoute())

        navigator.popToHome()

        assertEquals(listOf<NavKey>(reportTab, CaptureDetailRoute("debt")), reportStack.toList())
    }
}
