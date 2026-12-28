package com.emm.justchill.feature.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.TransactionRepository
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
private const val FAILED: String = "No pudimos leer tus movimientos"

@Serializable
private data object TabRoute : BottomBarRoute

@Serializable
private data object SettingsRoute : AppRoute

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

    private val transactions: FakeTransactionRepository = FakeTransactionRepository(spend(december(27), 1_200L))
    private val backStack: NavBackStack<NavKey> = NavBackStack(TabRoute, HomeRoute)
    private var isPageShown: Boolean by mutableStateOf(true)
    private val graph: KoinApplication = koinApplication {
        modules(
            homeModule,
            module {
                single<TransactionRepository> { transactions }
                single<TodayFlow> { FakeTodayFlow(MutableStateFlow(december(27))) }
            },
        )
    }

    @Test
    fun `the page draws the month of the ledger`() {
        render()

        composeRule.onNodeWithText("S/\u00A012.00", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the gear leaves through the navigator of the page`() {
        render()

        composeRule.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(listOf<NavKey>(TabRoute, HomeRoute, SettingsRoute), backStack.toList())
    }

    @Test
    fun `coming back to the page reads what could not be read`() {
        transactions.isReadable.value = false
        render()
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(FAILED).fetchSemanticsNodes().isNotEmpty()
        }

        isPageShown = false
        composeRule.waitForIdle()
        transactions.isReadable.value = true
        isPageShown = true

        composeRule.onNodeWithText("S/\u00A012.00", useUnmergedTree = true).assertExists()
    }

    private fun render() {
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
            entryProvider { homeEntries(bindings, onOpenSettings = { nav -> nav.push(SettingsRoute) }) }
        val entry: NavEntry<NavKey> = resolveEntry(HomeRoute)

        composeRule.setContent {
            KoinIsolatedContext(graph) {
                EmmTheme { if (isPageShown) entry.Content() }
            }
        }
        composeRule.waitForIdle()
    }
}
