package com.emm.justchill.feature.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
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
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeMonthLedgerRepository
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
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

private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L
private const val HOME_SCREEN: String = "home"
private const val FAILED: String = "No pudimos leer tus movimientos"

@Serializable
private data object TabRoute : BottomBarRoute

@Serializable
private data object SettingsRoute : AppRoute

@Serializable
private data object CopyRoute : AppRoute

@Serializable
private data class TransactionRoute(val transactionId: String) : AppRoute

private object SilentPlatformHostActions : PlatformHostActions {
    override val showGoogleSignIn: Boolean = false
    override val supportsPrivacyPolicy: Boolean = false
    override val supportsBackup: Boolean = false
    override val onShareText: (String, String) -> Unit = { _, _ -> }
    override val onOpenEmailApp: () -> Unit = {}
    override val requestExport: (String, String, (Boolean) -> Unit) -> Unit = { _, _, _ -> }
    override val requestImport: () -> Unit = {}
    override val shareCsv: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
}

@RunWith(RobolectricTestRunner::class)
class HomeEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val ledger: FakeMonthLedgerRepository = FakeMonthLedgerRepository(spend(december(27), 1_200L))
    private val backStack: NavBackStack<NavKey> = NavBackStack(TabRoute, HomeRoute)
    private var isPageShown: Boolean by mutableStateOf(true)
    private val graph: KoinApplication = koinApplication {
        modules(
            homeModule,
            module {
                single<MonthLedgerRepository> { ledger }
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

        assertEquals(listOf<NavKey>(TabRoute, HomeRoute, SettingsRoute), backStack.toList())
    }

    @Test
    fun `a double tap on a row opens its movement once`() {
        render()
        scrollToRow("Gasto S/\u00A012.00")

        composeRule.onNode(hasContentDescription("Gasto S/\u00A012.00")).performTouchInput { doubleClick() }

        assertEquals(
            listOf<NavKey>(TabRoute, HomeRoute, TransactionRoute("Spend-2026-12-27-1200")),
            backStack.toList(),
        )
    }

    @Test
    fun `an empty ledger leaves for a copy through the navigator of the page`() {
        ledger.transactions.value = emptyList()
        render()

        composeRule.onNodeWithText("Traer una copia").performScrollTo().performClick()

        assertEquals(listOf<NavKey>(TabRoute, HomeRoute, CopyRoute), backStack.toList())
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

    private fun pickDay(spoken: String) {
        openMonths()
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

    private fun render(setContent: (@Composable () -> Unit) -> Unit = composeRule::setContent) {
        val bindings = NavHostBindings(
            tabStacks = TabBackStacks(
                home = TabRoute,
                stacks = mapOf(TabRoute to backStack),
                selectedTab = mutableStateOf(TabRoute),
            ),
            snackbarHostState = SnackbarHostState(),
            platform = SilentPlatformHostActions,
            results = ScreenResults(
                createdCategory = ResultSlot(mutableStateOf(null)),
                savedMonth = ResultSlot(mutableStateOf(null)),
                pickedBackup = ResultSlot(mutableStateOf(null)),
            ),
            onMessage = { _, _, _ -> },
            onUndoable = { _, _, _ -> },
        )
        val resolveEntry: (NavKey) -> NavEntry<NavKey> =
            entryProvider {
                homeEntries(
                    bindings = bindings,
                    onOpenSettings = { nav -> nav.push(SettingsRoute) },
                    onOpenTransaction = { nav, transactionId -> nav.push(TransactionRoute(transactionId.value)) },
                    onBringCopy = { nav -> nav.push(CopyRoute) },
                )
            }
        val entry: NavEntry<NavKey> = resolveEntry(HomeRoute)

        setContent {
            val screens: SaveableStateHolder = rememberSaveableStateHolder()
            KoinIsolatedContext(graph) {
                EmmTheme { if (isPageShown) screens.SaveableStateProvider(HOME_SCREEN) { entry.Content() } }
            }
        }
        composeRule.waitForIdle()
    }
}
