package com.emm.justchill.feature.transaction.list

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.SeeTransactionRoute
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val PHONE_WIDTH: Dp = 360.dp
private val PHONE_HEIGHT: Dp = 640.dp
private const val CATEGORIES: Int = 20
private const val HEADER_DRAG: Float = 150f
private const val LONG_SUBTOTAL: String = "−${CURRENCY_PREFIX}1,234,567.89"
private const val LONG_NAME: String = "Cuidado personal y salud"
private val AUGUST: YearMonth = YearMonth(2026, Month.AUGUST)
private val JULY: YearMonth = YearMonth(2026, Month.JULY)
private val JUNE: YearMonth = YearMonth(2026, Month.JUNE)

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CategoriesViewTest {

    private val main: TestDispatcher = StandardTestDispatcher()

    @get:Rule(order = 0)
    val mainDispatcherRule = MainDispatcherRule(main)

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val categories: List<Category> = (1..CATEGORIES).map { index: Int -> categoryFixture("Rubro $index") }
    private val ledger: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(
        categories.mapIndexed { index: Int, category: Category -> purchaseOf(index + 1, category) } +
            transactionFixture(
                "seguro",
                TransactionType.Spend,
                123_456_789L,
                JULY,
                category = categoryFixture(LONG_NAME),
            ),
    )
    private val reselections: MutableSharedFlow<BottomBarRoute> = MutableSharedFlow(extraBufferCapacity = 1)
    private val savedMonth: ResultSlot<YearMonth> = ResultSlot(mutableStateOf(null))
    private var fontScale: Float by mutableFloatStateOf(1f)
    private lateinit var viewModel: SeeTransactionsViewModel
    private lateinit var backDispatcher: OnBackPressedDispatcher

    @Before
    fun openTheApp() {
        viewModel = SeeTransactionsViewModel(
            categoryRepository = FakeCategoryRepository(*categories.toTypedArray()),
            transactionRepository = FakeTransactionRepository(ledger),
            todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))),
            getCategoryGroups = GetCategoryGroups(grouping = main),
        )
        composeRule.setContent {
            backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            val density: Density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                EmmTheme {
                    Box(Modifier.requiredSize(PHONE_WIDTH, PHONE_HEIGHT)) {
                        SeeTransactionsScreen(
                            onEditTransaction = {},
                            vm = viewModel,
                            reselections = reselections,
                            savedMonth = savedMonth,
                        )
                    }
                }
            }
        }
        letResultsLand()
    }

    @Test
    fun `choosing Categorías swaps the movements for their groups`() {
        composeRule.onNode(purchase(1)).assertExists()

        choose("Categorías")

        group(CATEGORIES).assertIsDisplayed()
        composeRule.onAllNodes(hasContentDescription("movimiento compra", substring = true)).assertCountEquals(0)
    }

    @Test
    fun `a tap on a category lands on its movements`() {
        choose("Categorías")

        open(CATEGORIES)

        composeRule.onNode(hasText("Rubro $CATEGORIES") and isHeading()).assertIsDisplayed()
        composeRule.onNode(hasContentDescription("movimiento compra", substring = true)).assertIsDisplayed()
    }

    @Test
    fun `the system back returns to the same place of the categories`() {
        choose("Categorías")
        scrollTo(group = 1)
        val place: Float = scrolled()
        open(1)

        composeRule.runOnUiThread { backDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        group(1).assertIsDisplayed()
        assertEquals(place, scrolled())
    }

    @Test
    fun `the back key returns to the same place of the categories`() {
        choose("Categorías")
        scrollTo(group = 1)
        val place: Float = scrolled()
        open(1)

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitForIdle()

        group(1).assertIsDisplayed()
        assertEquals(place, scrolled())
    }

    @Test
    fun `back from a category opened in a search keeps the search`() {
        search()
        choose("Categorías")
        open(CATEGORIES)

        composeRule.runOnUiThread { backDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals("movimiento", viewModel.state.value.query)
        group(CATEGORIES).assertIsDisplayed()
    }

    @Test
    fun `opening the search focuses its field`() {
        send(SeeTransactionsIntent.ScreenChromeIntent.OnSearchRequested)

        composeRule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `opening the search a second time focuses its field again`() {
        send(SeeTransactionsIntent.ScreenChromeIntent.OnSearchRequested)
        send(SeeTransactionsIntent.ScreenChromeIntent.OnSearchClosed)

        send(SeeTransactionsIntent.ScreenChromeIntent.OnSearchRequested)

        composeRule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `back from a category opened in a search leaves its field without focus`() {
        send(SeeTransactionsIntent.ScreenChromeIntent.OnSearchRequested)
        search()
        choose("Categorías")
        open(CATEGORIES)

        composeRule.runOnUiThread { backDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction()).assertIsNotFocused()
    }

    @Test
    fun `a movement with a note shows no tag in an opened category`() {
        choose("Categorías")

        open(CATEGORIES)

        composeRule.onNode(hasContentDescription("movimiento compra", substring = true)).assertIsDisplayed()
        composeRule.onAllNodes(hasText("Rubro $CATEGORIES"), useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `a movement without a note shows its tag in an opened category`() {
        ledger.value = ledger.value.map { row -> row.copy(description = "") }
        letResultsLand()
        choose("Categorías")

        open(CATEGORIES)

        composeRule.onAllNodes(hasText("Rubro $CATEGORIES"), useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `changing the view leaves the top of the month where it was`() {
        list().performTouchInput { swipe(start = center, end = center.copy(y = center.y - HEADER_DRAG)) }
        composeRule.waitForIdle()
        val stripTop: Dp = composeRule.onNodeWithText("Lista").getUnclippedBoundsInRoot().top
        assertTrue(scrolled() > 0f, "the month did not scroll, so this proves nothing")

        choose("Categorías")

        group(CATEGORIES).assertIsDisplayed()
        assertEquals(stripTop, composeRule.onNodeWithText("Lista").getUnclippedBoundsInRoot().top)
    }

    @Test
    fun `each view of the results keeps its own place`() {
        search()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(purchase(CATEGORIES))
        val place: Float = scrolled()
        assertTrue(place > 0f, "the results did not scroll, so this proves nothing")

        choose("Categorías")
        assertEquals(0f, scrolled())
        choose("Lista")

        composeRule.onNode(purchase(CATEGORIES)).assertIsDisplayed()
        assertEquals(place, scrolled())
    }

    @Test
    fun `a tap on the open tab closes the category at the top of the page`() {
        choose("Categorías")
        scrollTo(group = 1)
        open(1)

        composeRule.runOnIdle { reselections.tryEmit(SeeTransactionRoute) }
        letResultsLand()

        composeRule.onNodeWithText("Categorías").assertIsDisplayed()
        assertEquals(0f, scrolled())
    }

    @Test
    fun `a movement saved from an opened category lands on the top of the categories`() {
        choose("Categorías")
        scrollTo(group = 1)
        open(1)

        savedMonth.post(AUGUST)
        letResultsLand()

        composeRule.onNodeWithText("Categorías").assertIsDisplayed()
        assertEquals(0f, scrolled())
    }

    @Test
    fun `a month with no movements shows no strip`() {
        composeRule.onAllNodes(isSelectable()).assertCountEquals(LedgerView.entries.size)

        send(SeeTransactionsIntent.OnMonthSelected(JUNE))
        letResultsLand()

        composeRule.onNodeWithText("Sin movimientos este mes").assertIsDisplayed()
        composeRule.onAllNodes(isSelectable()).assertCountEquals(0)
    }

    @Test
    fun `a search with no results shows no strip`() {
        send(SeeTransactionsIntent.OnQueryChanged("nada"))
        letResultsLand()

        composeRule.onNodeWithText("Sin resultados para «nada»").assertIsDisplayed()
        composeRule.onAllNodes(isSelectable()).assertCountEquals(0)
    }

    @Test
    fun `a category is a 48dp target`() {
        choose("Categorías")

        group(CATEGORIES).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `a long category never touches its subtotal at any font`() {
        atEveryFontOfTheLongCategory { scale: Float ->
            val name: DpRect = longName().getUnclippedBoundsInRoot()
            val subtotal: DpRect = longSubtotal().getUnclippedBoundsInRoot()
            val isApart: Boolean = name.right <= subtotal.left || name.bottom <= subtotal.top
            assertTrue(isApart, "at $scale the name $name touches $subtotal")
        }
    }

    @Test
    fun `the subtotal of a long category is whole at any font`() {
        atEveryFontOfTheLongCategory { scale: Float ->
            assertFalse(longSubtotal().isTextCut(), "at $scale the subtotal is cut")
        }
    }

    private fun atEveryFontOfTheLongCategory(check: (Float) -> Unit) {
        send(SeeTransactionsIntent.OnMonthSelected(JULY))
        letResultsLand()
        choose("Categorías")

        listOf(1f, 1.3f, 2f).forEach { scale: Float ->
            composeRule.runOnIdle { fontScale = scale }
            composeRule.waitForIdle()
            list().performScrollToNode(hasContentDescription("$LONG_NAME, Gasto $LONG_SUBTOTAL"))
            check(scale)
        }
    }

    private fun longName(): SemanticsNodeInteraction =
        composeRule.onNode(hasText(LONG_NAME) and hasAnySibling(hasText(LONG_SUBTOTAL)), useUnmergedTree = true)

    private fun longSubtotal(): SemanticsNodeInteraction =
        composeRule.onNode(hasText(LONG_SUBTOTAL) and hasAnySibling(hasText(LONG_NAME)), useUnmergedTree = true)

    private fun choose(view: String) {
        composeRule.onNodeWithText(view).performClick()
        letResultsLand()
    }

    private fun open(group: Int) {
        group(group).performClick()
        composeRule.waitForIdle()
    }

    private fun search() {
        send(SeeTransactionsIntent.OnQueryChanged("movimiento"))
        letResultsLand()
    }

    private fun scrollTo(group: Int) {
        list().performScrollToNode(groupRow(group))
        assertTrue(scrolled() > 0f, "the categories did not scroll, so this proves nothing")
    }

    private fun send(intent: SeeTransactionsIntent) {
        composeRule.runOnIdle { viewModel.onIntent(intent) }
        composeRule.waitForIdle()
    }

    private fun letResultsLand() {
        composeRule.waitForIdle()
        main.scheduler.advanceUntilIdle()
        composeRule.waitForIdle()
    }

    private fun list(): SemanticsNodeInteraction = composeRule.onNode(hasScrollToNodeAction())

    private fun group(index: Int): SemanticsNodeInteraction = composeRule.onNode(groupRow(index))

    private fun groupRow(index: Int): SemanticsMatcher =
        hasContentDescription("Rubro $index, Gasto −${CURRENCY_PREFIX}${index * 10}.00")

    private fun purchase(index: Int): SemanticsMatcher =
        hasContentDescription("movimiento compra $index,", substring = true)

    private fun scrolled(): Float =
        list().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
}

private fun purchaseOf(index: Int, category: Category): TransactionWithCategory = transactionFixture(
    id = "compra $index",
    type = TransactionType.Spend,
    cents = index * 1_000L,
    month = AUGUST,
    daysIntoMonth = index,
    category = category,
)
