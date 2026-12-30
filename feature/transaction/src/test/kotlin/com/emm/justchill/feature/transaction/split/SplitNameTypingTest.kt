package com.emm.justchill.feature.transaction.split

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.inOneFrame
import com.emm.justchill.feature.transaction.shownText
import com.emm.justchill.feature.transaction.tapping
import com.emm.justchill.feature.transaction.typing
import com.emm.justchill.feature.transaction.undoTypingIn
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

private const val ADD: String = "Agregar"
private const val LONGER_THAN_A_DOUBLE_TAP_MILLIS: Long = 1_000

@RunWith(RobolectricTestRunner::class)
class SplitNameTypingTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val ledger: SplitLedger = SplitLedger()
    private var viewModel: SplitSpendViewModel = ledger.openPage()

    @Test
    fun `a letter typed in the frame of the button goes in`() {
        open("Marí")

        composeRule.inOneFrame(name().typing("a"), tappingAdd())

        assertEquals(listOf("María"), people())
    }

    @Test
    fun `a letter typed in the frame of the done key goes in`() {
        open("Marí")

        composeRule.inOneFrame(name().typing("a"), pressingDone())

        assertEquals(listOf("María"), people())
    }

    @Test
    fun `the first letter typed in the frame of the done key goes in`() {
        open("")

        composeRule.inOneFrame(name().typing("M"), pressingDone())

        assertEquals(listOf("M"), people())
    }

    @Test
    fun `whoever goes in leaves the field empty`() {
        open("María")

        add()

        assertEquals("", name().shownText())
        name().assertIsFocused()
    }

    @Test
    fun `a double tap adds the person once`() {
        open("María")

        composeRule.inOneFrame(tappingAdd(), tappingAdd())

        assertAddedOnce()
    }

    @Test
    fun `the button with the done key adds the person once`() {
        open("María")

        composeRule.inOneFrame(tappingAdd(), pressingDone())

        assertAddedOnce()
    }

    @Test
    fun `a letter typed right after adding stays in the field`() {
        open("María")

        composeRule.inOneFrame(tappingAdd(), name().typing("L"), name().typing("u"))

        assertEquals("Lu", name().shownText())
        assertEquals(TextRange(2), cursor())
        assertEquals("Lu", viewModel.splitting.typed.name)
    }

    @Test
    fun `one name goes in after another without leaving the keyboard`() {
        open("")

        listOf("María", "Lucho", "Rosa").forEach { person: String ->
            name().performTextInput(person)
            name().performImeAction()
        }
        composeRule.waitForIdle()

        assertEquals(listOf("María", "Lucho", "Rosa"), people())
    }

    @Test
    fun `a share changed in its sheet leaves the name without the focus`() {
        open("Luis")
        add()
        name().assertIsFocused()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_DOUBLE_TAP_MILLIS)
        composeRule.onNodeWithContentDescription("cambiar la parte de Luis", substring = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("¿Cuánto le toca a Luis?").assertIsDisplayed()

        composeRule.onNodeWithText("Listo").performClick()
        composeRule.waitForIdle()

        assertNull(viewModel.splitting.openShare)
        name().assertIsNotFocused()
    }

    @Test
    fun `a known person picked empties the field`() {
        open("lu")

        composeRule.onNode(hasText("Luis") and isSelectable()).performClick()
        composeRule.waitForIdle()

        assertEquals("" to listOf("Luis"), name().shownText() to people())
    }

    @Test
    fun `a name already in stays in the field with its reason`() {
        open("Luis")
        add()
        type("luis")

        add()

        composeRule.onNodeWithText("Esa persona ya está en el reparto", useUnmergedTree = true).assertIsDisplayed()
        assertEquals("luis", name().shownText())
    }

    @Test
    fun `the reader named in the frame of the last letter is told why they are refused`() {
        open("T")

        composeRule.inOneFrame(name().typing("ú"), pressingDone())

        composeRule.onNodeWithText("Tú ya estás en el reparto", useUnmergedTree = true).assertIsDisplayed()
        assertEquals("Tú", name().shownText())
    }

    @Test
    fun `a name brought back by undo is the one that goes in`() {
        open("María")
        name().performTextReplacement("Rosa")
        composeRule.undoTypingIn(name())
        assertEquals("María", name().shownText())

        add()

        assertEquals(listOf("María"), people())
    }

    @Test
    fun `a name that undo brings back after it went in is refused`() {
        open("María")
        add()
        composeRule.undoTypingIn(name())
        assertEquals("María" to "María", name().shownText() to viewModel.splitting.typed.name)

        add()

        assertEquals(listOf("María") to NameRefusal.AlreadyIn, people() to viewModel.splitting.typed.refusal)
    }

    @Test
    fun `an undo during a save that fails is what goes in later`() {
        open("Luis")
        add()
        type("María")
        name().performTextReplacement("")
        composeRule.waitForIdle()
        val held: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.writes.gate = held
        ledger.writes.refusal = DomainException.DatabaseError(IllegalStateException("disk full"), isDefect = false)
        save()
        composeRule.undoTypingIn(name())
        held.complete(Unit)
        composeRule.waitForIdle()
        ledger.writes.refusal = null
        assertEquals("María" to "María", name().shownText() to viewModel.splitting.typed.name)

        add()
        save()

        assertEquals(listOf("Luis", "María"), storedNames())
    }

    @Test
    fun `nothing is typed while the split is being saved`() {
        open("Luis")
        add()
        ledger.writes.gate = CompletableDeferred()
        save()

        type("María")

        assertEquals("", name().shownText())
    }

    @Test
    fun `a name that came back after a recreation goes in as it is shown`() {
        open("Marí")
        type("a")
        name().performTextInputSelection(TextRange(1, 3))
        recreate()
        assertEquals("María" to TextRange(1, 3), name().shownText() to cursor())

        add()

        assertEquals(listOf("María"), people())
    }

    @Test
    fun `a name typed before the process ended does not come back`() {
        open("María")
        viewModel = ledger.openPage()

        recreate()

        assertEquals("" to "", name().shownText() to viewModel.splitting.typed.name)
    }

    @Test
    fun `whoever went in is stored as they were shown`() {
        open("Señora Inés")
        add()

        save()

        assertEquals(listOf("Señora Inés"), storedNames())
    }

    @Test
    fun `a letter typed in the frame of the arrow is asked about`() {
        open("")

        composeRule.inOneFrame(name().typing("M"), composeRule.onNodeWithContentDescription("Volver").tapping())

        assertAskedAboutTheLetter()
    }

    @Test
    fun `the back gesture asks about a name still in the field`() {
        open("M")

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        assertAskedAboutTheLetter()
    }

    @Test
    fun `with nothing to lose the back gesture is the system's`() {
        open("")

        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    private fun assertAskedAboutTheLetter() {
        composeRule.onNodeWithText("¿Salir sin guardar?").assertIsDisplayed()
        composeRule.onNodeWithText("Seguir editando").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("¿Salir sin guardar?").assertDoesNotExist()
        assertEquals("M" to "M", name().shownText() to viewModel.splitting.typed.name)
    }

    private fun assertAddedOnce() {
        assertEquals(listOf("María"), people())
        assertEquals("" to null, name().shownText() to viewModel.splitting.typed.refusal)
    }

    private fun open(text: String) {
        showPage()
        if (text.isNotEmpty()) type(text)
    }

    private fun showPage() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent {
                val state: SplitSpendUiState by viewModel.state.collectAsStateWithLifecycle()
                EmmTheme {
                    SplitSpendScreen(
                        state = state,
                        onIntent = viewModel::onIntent,
                        onSave = { viewModel.onIntent(SplitSpendIntent.SaveClicked) },
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showPage()
    }

    private fun type(text: String) {
        name().performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun add() {
        composeRule.onNodeWithText(ADD).performClick()
        composeRule.waitForIdle()
    }

    private fun save() {
        composeRule.onNodeWithText("Guardar el reparto").performClick()
        composeRule.waitForIdle()
    }

    private fun tappingAdd(): () -> Boolean = composeRule.onNodeWithText(ADD).tapping()

    private fun pressingDone(): () -> Boolean =
        checkNotNull(name().fetchSemanticsNode().config[SemanticsActions.OnImeAction].action)

    private fun people(): List<String> = viewModel.splitting.people.map(SplitPerson::name)

    private fun storedNames(): List<String> = ledger.writes.written.single().loans.map(Loan::personName)

    private fun name(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun cursor(): TextRange = name().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]
}
