package com.emm.justchill.feature.home.search

import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.foodCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

private const val LONGER_THAN_THE_PAUSE_MS: Long = 300L
private const val CLEAR: String = "Borrar búsqueda"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class SearchTypingTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val restoration = StateRestorationTester(composeRule)
    private val ledger = FakeTransactionSearchRepository(taxi(december(27), 1_200L))
    private var alive: SearchViewModel? = null
    private val viewModel: SearchViewModel
        get() = alive ?: newViewModel().also { alive = it }
    private var isPageShown: Boolean by mutableStateOf(true)

    @Test
    fun `the last word is the one read`() {
        render()

        listOf("t", "a", "x", "i").forEach { letter: String -> type(field(), letter) }
        assertEquals(emptyList(), ledger.asked)
        stopTyping()

        assertEquals(listOf(TransactionFilter(query = "taxi")), ledger.asked)
    }

    @Test
    fun `a word brought back by undo is the one read`() {
        render()
        type(field(), "taxi")
        stopTyping()
        field().performTextReplacement("pan")
        stopTyping()

        composeRule.undoTypingIn(field())
        stopTyping()

        assertEquals("taxi", field().shownText())
        assertEquals(listOf("taxi", "pan", "taxi"), ledger.asked.map(TransactionFilter::query))
    }

    @Test
    fun `a cleared word leaves nothing asked`() {
        render()
        type(field(), "taxi")

        composeRule.onNodeWithContentDescription(CLEAR).performClick()
        composeRule.waitForIdle()

        assertEquals("", field().shownText())
        assertEquals(SearchPage.NothingAsked, viewModel.state.value.page)
    }

    @Test
    fun `a word comes back after a recreation`() {
        render()
        type(field(), "taxi")

        restoration.emulateSavedInstanceStateRestore()

        assertEquals("taxi", field().shownText())
    }

    @Test
    fun `a word dies with the process`() {
        render()
        type(field(), "taxi")

        endTheProcess()

        assertEquals("", field().shownText())
    }

    @Test
    fun `a letter typed in the frame that opens a movement is there on the way back`() {
        render()
        type(field(), "tax")

        composeRule.inOneFrame(field().typing("i"), ::leaveThePage)
        isPageShown = true
        composeRule.waitForIdle()

        assertEquals("taxi", field().shownText())
    }

    @Test
    fun `a letter typed in the frame that closes the page is never read`() {
        render()

        composeRule.inOneFrame(field().typing("t"), ::leaveThePage, ::endTheViewModel)
        stopTyping()

        assertEquals(emptyList(), ledger.asked)
    }

    @Test
    fun `the categories follow a word brought back by undo`() {
        openCategories()
        type(sheetField(), "trans")
        sheetField().performTextReplacement("comi")
        composeRule.waitForIdle()

        composeRule.undoTypingIn(sheetField())

        assertEquals("trans", sheetField().shownText())
        category("Transporte").assertExists()
        category("Comida").assertDoesNotExist()
    }

    @Test
    fun `every category is back once the word is cleared`() {
        openCategories()
        type(sheetField(), "trans")
        category("Comida").assertDoesNotExist()

        inSheet(hasContentDescription(CLEAR)).performClick()

        category("Comida").assertExists()
    }

    @Test
    fun `the word of the categories comes back after a recreation`() {
        openCategories()
        type(sheetField(), "trans")

        restoration.emulateSavedInstanceStateRestore()

        assertEquals("trans", sheetField().shownText())
        category("Comida").assertDoesNotExist()
    }

    @Test
    fun `the word of the categories is there when their sheet opens after the process ends`() {
        openCategories()
        type(sheetField(), "trans")

        endTheProcess()
        composeRule.onNode(isDialog()).assertDoesNotExist()
        tapCategories()

        assertEquals("trans", sheetField().shownText())
    }

    @Test
    fun `a letter typed in the frame that closes the categories is gone when they open again`() {
        openCategories()

        composeRule.inOneFrame(sheetField().typing("t"), inSheet(hasText("Listo")).tapping())
        tapCategories()

        assertEquals("", sheetField().shownText())
        category("Comida").assertExists()
    }

    private fun openCategories() {
        render()
        tapCategories()
    }

    private fun tapCategories() {
        composeRule.onNodeWithContentDescription("Categoría").performClick()
        composeRule.waitForIdle()
    }

    private fun leaveThePage(): Boolean {
        isPageShown = false
        return true
    }

    private fun endTheViewModel(): Boolean {
        val store = ViewModelStore()
        store.put("search", viewModel)
        store.clear()
        return true
    }

    private fun endTheProcess() {
        alive = null
        restoration.emulateSavedInstanceStateRestore()
    }

    private fun type(field: SemanticsNodeInteraction, text: String) {
        field.performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun stopTyping() {
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            shadowOf(Looper.getMainLooper()).idleFor(LONGER_THAN_THE_PAUSE_MS, TimeUnit.MILLISECONDS)
        }
        composeRule.waitForIdle()
    }

    private fun field(): SemanticsNodeInteraction =
        composeRule.onNode(hasSetTextAction() and hasContentDescription("Buscar"))

    private fun sheetField(): SemanticsNodeInteraction = inSheet(hasSetTextAction())

    private fun category(name: String): SemanticsNodeInteraction = inSheet(isToggleable() and hasText(name))

    private fun inSheet(matcher: SemanticsMatcher): SemanticsNodeInteraction =
        composeRule.onNode(matcher and hasAnyAncestor(isDialog()))

    private fun newViewModel(): SearchViewModel = SearchViewModel(
        transactionSearchRepository = ledger,
        getCategoryOrder = GetCategoryOrderUseCase(FakeCategories(carCategory, foodCategory), TimeZone.UTC),
        todayFlow = FakeTodayFlow(MutableStateFlow(december(27))),
    )

    private fun render() {
        restoration.setContent {
            val shownViewModel: SearchViewModel = remember { viewModel }
            val state: SearchUiState by shownViewModel.state.collectAsStateWithLifecycle()
            EmmTheme {
                if (isPageShown) {
                    SearchScreen(state = state, onIntent = shownViewModel::onIntent, onBack = {}, onOpenTransaction = {})
                }
            }
        }
        composeRule.waitForIdle()
    }
}
