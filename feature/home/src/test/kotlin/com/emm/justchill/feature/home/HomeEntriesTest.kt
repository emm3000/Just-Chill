package com.emm.justchill.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeMonthLedgerRepository
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L
private const val HOME_SCREEN: String = "home"
private const val FAILED: String = "No pudimos leer tus movimientos"

@Serializable
private data object SettingsRoute : AppRoute

@Serializable
private data class TransactionRoute(val transactionId: String) : AppRoute

@RunWith(RobolectricTestRunner::class)
class HomeEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val ledger: FakeMonthLedgerRepository = FakeMonthLedgerRepository(spend(december(27), 1_200L))
    private val limits: FakeMonthlyLimits = FakeMonthlyLimits()
    private val backStack: NavBackStack<NavKey> = NavBackStack(HomeRoute)
    private val bindings: NavHostBindings = bindingsOver(backStack)
    private lateinit var navigator: AppNavigator
    private var isPageShown: Boolean by mutableStateOf(true)
    private var isCopyHosted: Boolean = false
    private var copiesAsked: Int = 0
    private var isBringingCopy: Boolean by mutableStateOf(false)
    private val graph: KoinApplication = koinApplication {
        modules(
            homeModule,
            module {
                single<MonthLedgerRepository> { ledger }
                single<MonthlyLimitRepository> { limits }
                single<LimitOffer> { HeldLimitOffer() }
                single<TodayFlow> { FakeTodayFlow(MutableStateFlow(december(27))) }
            },
        )
    }

    @Test
    fun `the page draws the month of the ledger`() {
        render()

        composeRule.onNodeWithText("Gastaste", substring = true).assert(hasText("S/\u00A012.00"))
    }

    @Test
    fun `the gear leaves through the navigator of the page`() {
        render()

        composeRule.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(listOf<NavKey>(HomeRoute, SettingsRoute), backStack.toList())
    }

    @Test
    fun `the magnifier opens the search once`() {
        render()

        composeRule.onNodeWithContentDescription("Buscar").performTouchInput { doubleClick() }

        assertEquals(listOf<NavKey>(HomeRoute, SearchRoute), backStack.toList())
    }

    @Test
    fun `a double tap on a row opens its movement once`() {
        render()
        scrollToRow("Gasto S/\u00A012.00")

        composeRule.onNode(hasContentDescription("Gasto S/\u00A012.00")).performTouchInput { doubleClick() }

        assertEquals(
            listOf<NavKey>(HomeRoute, TransactionRoute("Spend-2026-12-27-1200")),
            backStack.toList(),
        )
    }

    @Test
    fun `the offer opens the limit pad once`() {
        render()

        composeRule.onNodeWithText("Poner un límite").performScrollTo().performTouchInput { doubleClick() }

        assertEquals(listOf<NavKey>(HomeRoute, LimitPadRoute), backStack.toList())
    }

    @Test
    fun `the offer declined does not come back with the page`() {
        render()
        composeRule.onNodeWithText("Ahora no").performScrollTo().performClick()

        isPageShown = false
        composeRule.waitForIdle()
        isPageShown = true

        composeRule.onNodeWithText("Gastaste", substring = true).assertExists()
        composeRule.onNodeWithText("Ahora no").assertDoesNotExist()
    }

    @Test
    fun `a limit set on the pad is on the page that comes back`() {
        render()
        composeRule.onNodeWithText("Gastaste", substring = true).assertExists()

        isPageShown = false
        composeRule.waitForIdle()
        limits.changes = listOf(MonthlyLimit(DECEMBER, Money(180_000L)))
        isPageShown = true

        composeRule.onNodeWithText("Te quedan", substring = true).assert(hasText("S/\u00A01,788.00"))
    }

    @Test
    fun `an empty ledger brings a copy without leaving the page`() {
        ledger.transactions.value = emptyList()
        render()

        composeRule.onNodeWithText("Traer una copia").performScrollTo().performClick()

        assertEquals(1, copiesAsked)
        assertEquals(listOf<NavKey>(HomeRoute), backStack.toList())
    }

    @Test
    fun `the button waits while the copy is brought`() {
        ledger.transactions.value = emptyList()
        isBringingCopy = true

        render()

        composeRule.onNodeWithText("Traer una copia").assertIsNotEnabled()
    }

    @Test
    fun `a copy is hosted only while the ledger is empty`() {
        render()
        assertFalse(isCopyHosted)

        ledger.transactions.value = emptyList()
        composeRule.waitForIdle()
        assertTrue(isCopyHosted)

        ledger.transactions.value = listOf(spend(december(27), 1_200L))
        composeRule.waitForIdle()
        assertFalse(isCopyHosted)
    }

    @Test
    fun `a copy is hosted over its own movements until it has told what landed`() {
        ledger.transactions.value = emptyList()
        render()
        isBringingCopy = true

        ledger.transactions.value = listOf(spend(december(27), 1_200L))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Gastaste", substring = true).assertExists()
        assertTrue(isCopyHosted)

        isBringingCopy = false
        composeRule.waitForIdle()
        assertFalse(isCopyHosted)
    }

    @Test
    fun `a page recreated before the copy has told what landed hosts it again`() {
        val restoration = StateRestorationTester(composeRule)
        ledger.transactions.value = emptyList()
        render(restoration::setContent)
        isBringingCopy = true
        ledger.transactions.value = listOf(spend(december(27), 1_200L))
        composeRule.waitForIdle()

        restoration.emulateSavedInstanceStateRestore()

        assertTrue(isCopyHosted)
    }

    @Test
    fun `the page is where it was after opening a movement`() {
        ledger.transactions.value = (1..40).map { cents: Int -> spend(december(27), cents.toLong()) }
        render()
        scrollToRow("Gasto S/\u00A00.30")
        val top: Dp = topOfRow("Gasto S/\u00A00.30")

        isPageShown = false
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Gasto S/\u00A00.30").assertDoesNotExist()
        isPageShown = true

        assertEquals(top, topOfRow("Gasto S/\u00A00.30"))
    }

    @Test
    fun `the page is where it was after the activity is recreated`() {
        ledger.transactions.value = (1..40).map { cents: Int -> spend(december(27), cents.toLong()) }
        val restoration = StateRestorationTester(composeRule)
        render(restoration::setContent)
        scrollToRow("Gasto S/\u00A00.30")
        val top: Dp = topOfRow("Gasto S/\u00A00.30")

        restoration.emulateSavedInstanceStateRestore()

        assertEquals(top, topOfRow("Gasto S/\u00A00.30"))
    }

    @Test
    fun `coming back to the page reads what could not be read`() {
        ledger.isReadable.value = false
        render()
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(FAILED).fetchSemanticsNodes().isNotEmpty()
        }

        isPageShown = false
        composeRule.waitForIdle()
        ledger.isReadable.value = true
        isPageShown = true

        composeRule.onNodeWithText("Gastaste", substring = true).assert(hasText("S/\u00A012.00"))
    }

    @Test
    fun `a tap on the open tab takes the list to its top`() {
        ledger.transactions.value = monthOfRows()
        render()
        pickDay("martes 15 de diciembre")

        composeRule.runOnIdle { navigator.selectTab(HomeRoute) }

        composeRule.onNodeWithText("Gastaste", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a movement saved in a closed month lands on that month`() {
        ledger.transactions.value = november(1).monthRows() + december(1).monthRows()
        render()

        saveFromThePadIn(YearMonth.of(november(1)))

        composeRule.onNodeWithText("Gastaste en noviembre", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a movement saved in the month shown lands on the top of the list`() {
        ledger.transactions.value = monthOfRows()
        render()
        pickDay("martes 15 de diciembre")

        saveFromThePadIn(YearMonth.of(december(27)))

        composeRule.onNodeWithText("Gastaste", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the month of a saved movement is applied once`() {
        ledger.transactions.value = november(1).monthRows() + december(1).monthRows()
        render()
        saveFromThePadIn(YearMonth.of(november(1)))
        composeRule.onNodeWithText("Noviembre").performClick()
        composeRule.onNode(hasContentDescription("Diciembre 2026") and hasClickAction()).performClick()
        pickDayOfTheOpenSheet("martes 15 de diciembre")

        isPageShown = false
        composeRule.waitForIdle()
        isPageShown = true

        assertEquals(topOfTheList(), topOfDay("Martes 15"))
    }

    @Test
    fun `picking a day takes the list to it`() {
        ledger.transactions.value = monthOfRows()
        render()

        pickDay("martes 15 de diciembre")

        composeRule.onNode(isDialog()).assertDoesNotExist()
        assertEquals(topOfTheList(), topOfDay("Martes 15"))
    }

    @Test
    fun `picking the last day of the list shows it whole`() {
        ledger.transactions.value = monthOfRows()
        render()

        pickDay("martes 1 de diciembre")

        composeRule.onNode(isHeading() and hasText("Martes 1")).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Gasto S/\u00A00.01").assertIsDisplayed()
    }

    @Test
    fun `the day picked keeps its place when a write arrives`() {
        ledger.transactions.value = monthOfRows()
        render()
        pickDay("martes 15 de diciembre")

        ledger.transactions.value += spend(december(27), 9_900L)
        composeRule.waitForIdle()

        assertEquals(topOfTheList(), topOfDay("Martes 15"))
    }

    @Test
    fun `picking a day of another month takes the list to it`() {
        ledger.transactions.value =
            november(1).monthRows() + spend(december(27), 1_200L)
        render()
        openMonths()
        composeRule.onNode(hasContentDescription("Noviembre 2026") and hasClickAction()).performClick()

        composeRule.onNode(hasContentDescription("viernes 20 de noviembre", substring = true)).performClick()

        assertEquals(topOfTheList(), topOfDay("Viernes 20"))
    }

    @Test
    fun `another month opens on its answer`() {
        ledger.transactions.value = november(1).monthRows() + december(1).monthRows()
        render()
        pickDay("martes 15 de diciembre")

        composeRule.onNodeWithText("Diciembre").performClick()
        composeRule.onNode(hasContentDescription("Noviembre 2026") and hasClickAction()).performClick()

        composeRule.onNodeWithText("Gastaste en noviembre", substring = true).assertExists()
    }

    @Test
    fun `a closed month is where it was after opening a movement`() {
        ledger.transactions.value = november(1).monthRows() + spend(december(27), 1_200L)
        render()
        openMonths()
        composeRule.onNode(hasContentDescription("Noviembre 2026") and hasClickAction()).performClick()
        composeRule.onNode(hasContentDescription("viernes 20 de noviembre", substring = true)).performClick()
        val top: Dp = topOfDay("Viernes 20")

        isPageShown = false
        composeRule.waitForIdle()
        isPageShown = true

        assertEquals(top, topOfDay("Viernes 20"))
    }

    private fun monthOfRows(): List<TransactionWithCategory> = december(1).monthRows()

    private fun LocalDate.monthRows(): List<TransactionWithCategory> = YearMonth.of(this).dates()
        .filter { date: LocalDate -> date <= december(27) }
        .map { date: LocalDate -> spend(date, date.day.toLong()) }

    private fun openMonths() {
        composeRule.onNodeWithText("Diciembre").performClick()
    }

    private fun saveFromThePadIn(month: YearMonth) {
        isPageShown = false
        composeRule.waitForIdle()
        composeRule.runOnIdle { bindings.results.savedMonth.post(month) }
        isPageShown = true
        composeRule.waitForIdle()
    }

    private fun pickDay(spoken: String) {
        openMonths()
        pickDayOfTheOpenSheet(spoken)
    }

    private fun pickDayOfTheOpenSheet(spoken: String) {
        composeRule.onNode(hasContentDescription(spoken, substring = true)).performClick()
        composeRule.waitForIdle()
    }

    private fun topOfTheList(): Dp = composeRule.onNode(hasScrollToNodeAction()).getUnclippedBoundsInRoot().top

    private fun topOfDay(title: String): Dp =
        composeRule.onNode(isHeading() and hasText(title)).getUnclippedBoundsInRoot().top

    private fun scrollToRow(spoken: String) {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription(spoken))
    }

    private fun topOfRow(spoken: String): Dp =
        composeRule.onNodeWithContentDescription(spoken).getUnclippedBoundsInRoot().top

    @Composable
    private fun HostOfACopy(page: @Composable (isBringing: Boolean, onBringCopy: () -> Unit) -> Unit) {
        DisposableEffect(Unit) {
            isCopyHosted = true
            onDispose { isCopyHosted = false }
        }
        page(isBringingCopy) { copiesAsked++ }
    }

    private fun render(setContent: (@Composable () -> Unit) -> Unit = composeRule::setContent) {
        val resolveEntry: (NavKey) -> NavEntry<NavKey> =
            entryProvider {
                homeEntries(
                    bindings = bindings,
                    onOpenSettings = { nav -> nav.push(SettingsRoute) },
                    onOpenTransaction = { nav, transactionId -> nav.push(TransactionRoute(transactionId.value)) },
                    bringCopyHost = { page -> HostOfACopy(page) },
                )
            }
        val entry: NavEntry<NavKey> = resolveEntry(HomeRoute)

        setContent {
            navigator = rememberAppNavigator(bindings.tabStacks)
            val screens: SaveableStateHolder = rememberSaveableStateHolder()
            KoinIsolatedContext(graph) {
                EmmTheme { if (isPageShown) screens.SaveableStateProvider(HOME_SCREEN) { entry.Content() } }
            }
        }
        composeRule.waitForIdle()
    }
}
