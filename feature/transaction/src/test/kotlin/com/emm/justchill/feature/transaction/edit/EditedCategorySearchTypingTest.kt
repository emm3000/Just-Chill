package com.emm.justchill.feature.transaction.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.inOneFrame
import com.emm.justchill.feature.transaction.shownText
import com.emm.justchill.feature.transaction.tapping
import com.emm.justchill.feature.transaction.typing
import com.emm.justchill.feature.transaction.undoTypingIn
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class EditedCategorySearchTypingTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val restoration = StateRestorationTester(composeRule)
    private val ledger = EditorLedger()
    private val requests: MutableList<NewCategoryRequest> = mutableListOf()
    private var alive: EditTransactionViewModel? = null
    private val editor: EditTransactionViewModel
        get() = alive ?: ledger.openEditor().also { alive = it }

    @Test
    fun `the sheet opens without the keyboard`() {
        showTheSheet()

        field().assertIsNotFocused()
    }

    @Test
    fun `a letter typed in the frame of Crear is in the name`() {
        showTheSheet()
        type("mascota")

        composeRule.inOneFrame(field().typing("s"), inSheet(hasText("Crear «Mascota»")).tapping())

        assertEquals(listOf("Mascotas"), requests.map(NewCategoryRequest::name))
    }

    @Test
    fun `the chips follow a word brought back by undo`() {
        showTheSheet()
        type("trans")
        field().performTextReplacement("comi")
        composeRule.waitForIdle()

        composeRule.undoTypingIn(field())

        assertEquals("trans", field().shownText())
        chip("Transporte").assertExists()
        chip("Comida").assertDoesNotExist()
    }

    @Test
    fun `every chip is back once the word is cleared`() {
        showTheSheet()
        type("trans")
        chip("Comida").assertDoesNotExist()

        inSheet(hasContentDescription("Borrar búsqueda")).performClick()

        chip("Comida").assertExists()
    }

    @Test
    fun `the word comes back after a recreation`() {
        showTheSheet()
        type("trans")

        restoration.emulateSavedInstanceStateRestore()

        assertEquals("trans", field().shownText())
        chip("Comida").assertDoesNotExist()
    }

    @Test
    fun `the word is there when the sheet opens after the process ends`() {
        showTheSheet()
        type("trans")

        alive = null
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNode(isDialog()).assertDoesNotExist()
        openTheSheet()

        assertEquals("trans", field().shownText())
    }

    @Test
    fun `a letter typed in the frame that closes the sheet is gone when it opens again`() {
        showTheSheet()

        composeRule.inOneFrame(field().typing("t"), ::closeTheSheet)
        openTheSheet()

        assertEquals("", field().shownText())
        chip("Comida").assertExists()
    }

    private fun type(text: String) {
        field().performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun closeTheSheet(): Boolean {
        editor.onIntent(EditTransactionIntent.SheetDismissed)
        return true
    }

    private fun openTheSheet() {
        editor.onIntent(EditTransactionIntent.SheetRequested(EditTransactionSheet.Category))
        composeRule.waitForIdle()
    }

    private fun field(): SemanticsNodeInteraction = inSheet(hasSetTextAction())

    private fun chip(name: String): SemanticsNodeInteraction = inSheet(hasText(name))

    private fun inSheet(matcher: SemanticsMatcher): SemanticsNodeInteraction =
        composeRule.onNode(matcher and hasAnyAncestor(isDialog()))

    private fun showTheSheet() {
        restoration.setContent {
            val shownEditor: EditTransactionViewModel = remember { editor }
            val state: EditTransactionUiState by shownEditor.state.collectAsStateWithLifecycle()
            EmmTheme {
                EditTransactionScreen(
                    state = state,
                    onIntent = shownEditor::onIntent,
                    onSplit = {},
                    onAddNewCategory = requests::add,
                    onAddNewAccount = { true },
                )
            }
        }
        composeRule.waitForIdle()
        openTheSheet()
    }
}
