package com.emm.justchill.feature.home.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.TransactionSearchRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.HomeRoute
import com.emm.justchill.feature.home.SearchRoute
import com.emm.justchill.feature.home.TabRoute
import com.emm.justchill.feature.home.bindingsOver
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.homeModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

private const val ANSWERED_WITHIN_MS: Long = 10_000L
private const val SEARCH_SCREEN: String = "search"
private const val FAR_ROW: String = "Taxi 30"
private const val ROW_AFTER_IT: String = "Taxi 31"

@Serializable
private data class TransactionRoute(val transactionId: String) : AppRoute

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class SearchEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val ledger: FakeTransactionSearchRepository = FakeTransactionSearchRepository(*manyTaxis())
    private val backStack: NavBackStack<NavKey> = NavBackStack(TabRoute, HomeRoute, SearchRoute)
    private var isPageShown: Boolean by mutableStateOf(true)
    private val graph: KoinApplication = koinApplication {
        modules(
            homeModule,
            module {
                single<TransactionSearchRepository> { ledger }
                single<CategoryRepository> { FakeCategories(carCategory) }
                single<TodayFlow> { FakeTodayFlow(MutableStateFlow(december(27))) }
            },
        )
    }

    @Test
    fun `the arrow goes back to the month`() {
        render()

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf<NavKey>(TabRoute, HomeRoute), backStack.toList())
    }

    @Test
    fun `a double tap on a movement opens it once`() {
        ledger.transactions.value = listOf(taxi(december(27), 1_200L))
        render()
        type("taxi", waitingFor = "Taxi")

        composeRule.onNodeWithContentDescription("Gasto S/\u00A012.00").performTouchInput { doubleClick() }

        assertEquals(
            listOf<NavKey>(TabRoute, HomeRoute, SearchRoute, TransactionRoute("Taxi-2026-12-27-1200")),
            backStack.toList(),
        )
    }

    @Test
    fun `coming back from a movement keeps the word`() {
        render()
        type("taxi", waitingFor = "Taxi 1")

        leaveAndComeBack()

        field().assertTextContains("taxi")
    }

    @Test
    fun `coming back from a movement keeps the place`() {
        render()
        type("taxi", waitingFor = "Taxi 1")
        scrollTo(FAR_ROW)
        val top: Dp = topOf(FAR_ROW)

        leaveAndComeBack()

        assertEquals(top, topOf(FAR_ROW))
    }

    @Test
    fun `coming back from a movement that was deleted keeps the place`() {
        render()
        type("taxi", waitingFor = "Taxi 1")
        scrollTo(ROW_AFTER_IT)
        scrollTo(FAR_ROW)
        val top: Dp = topOf(FAR_ROW)

        leaveAndComeBack {
            ledger.transactions.value = ledger.transactions.value
                .filterNot { row: TransactionWithCategory -> row.description == ROW_AFTER_IT }
        }

        composeRule.onNodeWithText(ROW_AFTER_IT).assertDoesNotExist()
        assertEquals(top, topOf(FAR_ROW))
    }

    @Test
    fun `coming back from a movement does not open the keyboard`() {
        render()
        field().assertIsFocused()

        leaveAndComeBack()

        field().assertIsNotFocused()
    }

    @Test
    fun `another word starts at the top`() {
        render()
        type("taxi", waitingFor = "Taxi 1")
        scrollTo(FAR_ROW)
        composeRule.onNodeWithText("Taxi 1").assertDoesNotExist()

        field().performTextReplacement("tax")
        composeRule.waitUntil(timeoutMillis = ANSWERED_WITHIN_MS) { isShown("Taxi 1") }

        composeRule.onNodeWithText("Diciembre", substring = true).assertExists()
    }

    private fun manyTaxis(): Array<TransactionWithCategory> = Array(40) { index: Int ->
        taxi(december(27), 100L, note = "Taxi ${index + 1}")
    }

    private fun field(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun type(text: String, waitingFor: String) {
        field().performTextInput(text)
        composeRule.waitUntil(timeoutMillis = ANSWERED_WITHIN_MS) { isShown(waitingFor) }
    }

    private fun isShown(title: String): Boolean =
        composeRule.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()

    private fun scrollTo(title: String) {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(title))
    }

    private fun topOf(title: String): Dp = composeRule.onNodeWithText(title).getUnclippedBoundsInRoot().top

    private fun leaveAndComeBack(meanwhile: () -> Unit = {}) {
        isPageShown = false
        composeRule.waitForIdle()
        field().assertDoesNotExist()
        meanwhile()
        composeRule.waitForIdle()
        isPageShown = true
        composeRule.waitForIdle()
    }

    private fun render() {
        val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider {
            searchEntries(
                bindings = bindingsOver(backStack),
                onOpenTransaction = { nav, transactionId -> nav.push(TransactionRoute(transactionId.value)) },
            )
        }
        val entry: NavEntry<NavKey> = resolveEntry(SearchRoute)

        composeRule.setContent { SearchHost(entry) }
        composeRule.waitForIdle()
    }

    @Composable
    private fun SearchHost(entry: NavEntry<NavKey>) {
        val screens: SaveableStateHolder = rememberSaveableStateHolder()
        KoinIsolatedContext(graph) {
            EmmTheme { if (isPageShown) screens.SaveableStateProvider(SEARCH_SCREEN) { entry.Content() } }
        }
    }
}
