package com.emm.justchill.feature.home.search

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.AccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.search.SearchIntent.SheetIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import android.view.KeyEvent as NativeKeyEvent

private const val NOT_A_LETTER: Int = 0
private const val CURRENCY: String = "S/\u00A0"

private object CtrlZ : NativeKeyEvent(0, 0, ACTION_DOWN, KEYCODE_Z, 0, META_CTRL_ON) {

    override fun getUnicodeChar(): Int = NOT_A_LETTER
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class AmountsTypingTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val viewModel: SearchViewModel = SearchViewModel(
        transactionSearchRepository = FakeTransactionSearchRepository(),
        getCategoryOrder = GetCategoryOrderUseCase(FakeCategories(carCategory), TimeZone.UTC),
        todayFlow = FakeTodayFlow(MutableStateFlow(december(27))),
    )

    @Test
    fun `a digit typed in the frame of the button is searched`() {
        openAmounts()
        type(smallest(), "1")

        inOneFrame(smallest().typing("0"), doneButton().tapping())

        assertEquals(TransactionFilter(minAmount = Money(1_000L)), searched())
    }

    @Test
    fun `a digit typed in the frame of the done key is searched`() {
        openAmounts()
        type(largest(), "5")

        inOneFrame(largest().typing("0"), largest().pressingDone())

        assertEquals(TransactionFilter(maxAmount = Money(5_000L)), searched())
    }

    @Test
    fun `a digit typed in the frame of Back is searched`() {
        openAmounts()
        type(smallest(), "1")

        inOneFrame(smallest().typing("0"), ::goBack)

        assertEquals(TransactionFilter(minAmount = Money(1_000L)), searched())
    }

    @Test
    fun `a digit typed in the frame of a tap outside is searched`() {
        openAmounts()
        type(smallest(), "1")

        inOneFrame(smallest().typing("0"), outside().tapping())

        assertEquals(TransactionFilter(minAmount = Money(1_000L)), searched())
    }

    @Test
    fun `an amount brought back by undo is the one searched`() {
        openAmounts(TransactionFilter(minAmount = Money(1_000L)))
        smallest().performTextReplacement("25")
        undoTyping()
        assertEquals("${CURRENCY}10", smallest().shownText())

        close()

        assertEquals(TransactionFilter(minAmount = Money(1_000L)), searched())
    }

    @Test
    fun `an amount that came back after a recreation is searched as it is shown`() {
        openAmounts()
        type(smallest(), "10,5")
        composeRule.activityRule.scenario.recreate()
        show()
        assertEquals("${CURRENCY}10.5", smallest().shownText())

        close()

        assertEquals(TransactionFilter(minAmount = Money(1_050L)), searched())
    }

    @Test
    fun `a digit typed in the frame that quits the range does not bring it back`() {
        openAmounts(TransactionFilter(minAmount = Money(1_000L)))

        inOneFrame(smallest().typing("5"), quitButton().tapping())

        assertEquals(TransactionFilter.None, searched())
        openAmounts()
        assertEquals("", smallest().shownText())
    }

    @Test
    fun `a comma stays as it was typed`() {
        openAmounts()

        type(smallest(), "10,5")

        assertEquals("${CURRENCY}10,5", smallest().shownText())
    }

    @Test
    fun `what is no amount does not reach the field`() {
        openAmounts()
        type(smallest(), "12.34")

        listOf("5", ".", ",", "a", " ").forEach { refused: String ->
            type(smallest(), refused)
            assertEquals("${CURRENCY}12.34", smallest().shownText(), "after \"$refused\"")
        }
    }

    @Test
    fun `what is no amount does not reach the middle of the field`() {
        openAmounts()
        type(smallest(), "1234567.25")
        smallest().performTextInputSelection(TextRange(3))

        listOf("8", ".", ",", "a", "8.9").forEach { refused: String ->
            type(smallest(), refused)
            assertEquals("${CURRENCY}1234567.25", smallest().shownText(), "after \"$refused\"")
        }
    }

    @Test
    fun `a pasted text that is no amount leaves the field as it was`() {
        openAmounts()
        type(smallest(), "12")

        listOf("abc", "1.234", "1.2.3", "12345678").forEach { pasted: String ->
            smallest().performTextReplacement(pasted)
            composeRule.waitForIdle()
            assertEquals("${CURRENCY}12", smallest().shownText(), "after \"$pasted\"")
        }
    }

    @Test
    fun `an amount pasted between spaces is searched`() {
        openAmounts()

        type(smallest(), " 12.5 ")
        close()

        assertEquals(TransactionFilter(minAmount = Money(1_250L)), searched())
    }

    @Test
    fun `an amount copied from one end is pasted in the other`() {
        openAmounts()
        type(smallest(), "10")
        selectAll(smallest())

        run(smallest(), SemanticsActions.CopyText)
        run(largest(), SemanticsActions.PasteText)
        close()

        assertEquals(TransactionFilter(minAmount = Money(1_000L), maxAmount = Money(1_000L)), searched())
    }

    @Test
    fun `an amount that was cut is pasted back`() {
        openAmounts()
        type(smallest(), "10")
        selectAll(smallest())

        run(smallest(), SemanticsActions.CutText)
        assertEquals("", smallest().shownText())
        run(smallest(), SemanticsActions.PasteText)

        assertEquals("${CURRENCY}10", smallest().shownText())
    }

    @Test
    fun `an amount pasted with its currency goes where the cursor is`() {
        openAmounts()
        type(smallest(), "10")
        smallest().performTextInputSelection(TextRange(1))

        type(smallest(), "${CURRENCY}5")

        assertEquals("${CURRENCY}150", smallest().shownText())
        assertEquals(TextRange(CURRENCY.length + 2), smallest().cursor())
    }

    @Test
    fun `the currency leaves with the last digit`() {
        openAmounts()
        assertEquals("", smallest().shownText())

        type(smallest(), "1")
        assertEquals("${CURRENCY}1", smallest().shownText())

        smallest().performTextReplacement("")
        assertEquals("", smallest().shownText())
    }

    @Test
    fun `spaces left alone have no currency`() {
        openAmounts()
        type(smallest(), " 1")
        smallest().performTextInputSelection(TextRange(1, 2))

        type(smallest(), "")

        assertEquals(" ", smallest().shownText())
    }

    @Test
    fun `a selection never ends inside the currency`() {
        openAmounts()
        type(smallest(), "10")
        val select: (Int, Int, Boolean) -> Boolean =
            assertNotNull(smallest().fetchSemanticsNode().config[SemanticsActions.SetSelection].action)

        (0..CURRENCY.length).forEach { start: Int ->
            composeRule.runOnUiThread { select(start, CURRENCY.length + 1, false) }
            composeRule.waitForIdle()
            assertOutsideTheCurrency(smallest().cursor())
        }
    }

    @Test
    fun `TalkBack hears the amount with its currency`() {
        openAmounts()

        type(smallest(), "10.5")

        val node: SemanticsNode = smallest().fetchSemanticsNode()
        val view: View = (node.root as ViewRootForTest).view
        val told: AccessibilityNodeInfo? = composeRule.runOnUiThread {
            view.accessibilityNodeProvider.createAccessibilityNodeInfo(node.id)
        }
        assertEquals("${CURRENCY}10.5", told?.text?.toString())
    }

    private fun assertOutsideTheCurrency(cursor: TextRange) {
        val inside: IntRange = 1..<CURRENCY.length
        assertTrue(cursor.start !in inside && cursor.end !in inside, "$cursor is inside the currency")
    }

    private fun openAmounts(applied: TransactionFilter? = null) {
        if (applied != null) {
            val range: TypedAmountRange = applied.toTypedAmountRange()
            viewModel.onIntent(SheetIntent.AmountsClicked)
            viewModel.onIntent(SheetIntent.SmallestAmountTyped(range.smallest.text))
            viewModel.onIntent(SheetIntent.AmountsClosed(range.smallest.text, range.largest.text))
        }
        viewModel.onIntent(SheetIntent.AmountsClicked)
        show()
    }

    private fun show() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent {
                val state: SearchUiState by viewModel.state.collectAsStateWithLifecycle()
                EmmTheme {
                    SearchScreen(state = state, onIntent = viewModel::onIntent, onBack = {}, onOpenTransaction = {})
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun searched(): TransactionFilter {
        assertNull(viewModel.state.value.openSheet)
        return viewModel.state.value.filter
    }

    private fun type(field: SemanticsNodeInteraction, text: String) {
        field.performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun selectAll(field: SemanticsNodeInteraction) {
        field.performTextInputSelection(TextRange(0, field.shownText().length - CURRENCY.length))
        composeRule.waitForIdle()
    }

    private fun run(field: SemanticsNodeInteraction, key: SemanticsPropertyKey<AccessibilityAction<() -> Boolean>>) {
        inOneFrame(checkNotNull(field.fetchSemanticsNode().config[key].action))
    }

    private fun close() {
        doneButton().performClick()
        composeRule.waitForIdle()
    }

    private fun undoTyping() {
        smallest().performClick()
        smallest().performKeyPress(KeyEvent(CtrlZ))
        composeRule.waitForIdle()
    }

    private fun goBack(): Boolean {
        checkNotNull(ShadowDialog.getLatestDialog() as? ComponentDialog).onBackPressedDispatcher.onBackPressed()
        return true
    }

    private fun inOneFrame(vararg actions: () -> Boolean) {
        composeRule.runOnUiThread { actions.forEach { action: () -> Boolean -> check(action()) } }
        composeRule.waitForIdle()
    }

    private fun smallest(): SemanticsNodeInteraction = inSheet(hasSetTextAction() and hasContentDescription("Desde"))

    private fun largest(): SemanticsNodeInteraction = inSheet(hasSetTextAction() and hasContentDescription("Hasta"))

    private fun doneButton(): SemanticsNodeInteraction = inSheet(hasText("Listo"))

    private fun quitButton(): SemanticsNodeInteraction = inSheet(hasContentDescription("Quitar el filtro"))

    private fun outside(): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription("Close sheet")

    private fun inSheet(matcher: SemanticsMatcher): SemanticsNodeInteraction =
        composeRule.onNode(matcher and hasAnyAncestor(isDialog()))
}

private fun SemanticsNodeInteraction.shownText(): String =
    fetchSemanticsNode().config[SemanticsProperties.EditableText].text

private fun SemanticsNodeInteraction.cursor(): TextRange =
    fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

private fun SemanticsNodeInteraction.typing(letter: String): () -> Boolean {
    val insert: (AnnotatedString) -> Boolean =
        checkNotNull(fetchSemanticsNode().config[SemanticsActions.InsertTextAtCursor].action)
    return { insert(AnnotatedString(letter)) }
}

private fun SemanticsNodeInteraction.tapping(): () -> Boolean =
    checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnClick].action)

private fun SemanticsNodeInteraction.pressingDone(): () -> Boolean =
    checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnImeAction].action)
