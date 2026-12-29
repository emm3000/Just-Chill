package com.emm.justchill.feature.transaction.capture

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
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
class CategorySearchTypingTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val restoration = StateRestorationTester(composeRule)
    private val ledger = PadLedger()
    private val requests: MutableList<NewCategoryRequest> = mutableListOf()
    private var pad: AddTransactionViewModel by mutableStateOf(ledger.openPad())

    @Test
    fun `the sheet opens without the keyboard`() {
        openTheSheet()

        field().assertIsNotFocused()
    }

    @Test
    fun `a letter typed in the frame of Crear is in the name`() {
        openTheSheet()
        type("mascota")

        composeRule.inOneFrame(field().typing("s"), inSheet(hasText("Crear «Mascota»")).tapping())

        assertEquals(listOf("Mascotas"), requests.map(NewCategoryRequest::name))
    }

    @Test
    fun `a letter typed while the sheet leaves is not in the name`() {
        openTheSheet()
        type("mascota")

        composeRule.inOneFrame(inSheet(hasText("Crear «Mascota»")).tapping(), field().typing("s"))

        assertEquals(listOf("Mascota"), requests.map(NewCategoryRequest::name))
    }

    @Test
    fun `the chips follow a word brought back by undo`() {
        openTheSheet()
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
        openTheSheet()
        type("trans")
        chip("Comida").assertDoesNotExist()

        inSheet(hasContentDescription("Borrar búsqueda")).performClick()

        chip("Comida").assertExists()
    }

    @Test
    fun `the word comes back after a recreation`() {
        openTheSheet()
        type("trans")

        restoration.emulateSavedInstanceStateRestore()

        assertEquals("trans", field().shownText())
        chip("Comida").assertDoesNotExist()
    }

    @Test
    fun `the word comes back with its sheet after the process ends`() {
        openTheSheet()
        type("trans")

        pad = ledger.openPadAfterProcessDeath()
        restoration.emulateSavedInstanceStateRestore()

        assertEquals("trans", field().shownText())
        chip("Comida").assertDoesNotExist()
    }

    @Test
    fun `a letter typed in the frame that closes the sheet is gone when it opens again`() {
        openTheSheet()

        composeRule.inOneFrame(field().typing("t"), ::closeTheSheet)
        tapMore()

        assertEquals("", field().shownText())
        chip("Comida").assertExists()
    }

    private fun type(text: String) {
        field().performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun closeTheSheet(): Boolean {
        pad.onIntent(AddTransactionIntent.OnSheetDismissed)
        return true
    }

    private fun field(): SemanticsNodeInteraction = inSheet(hasSetTextAction())

    private fun chip(name: String): SemanticsNodeInteraction = inSheet(hasText(name))

    private fun inSheet(matcher: SemanticsMatcher): SemanticsNodeInteraction =
        composeRule.onNode(matcher and hasAnyAncestor(isDialog()))

    private fun tapMore() {
        composeRule.onNodeWithContentDescription("Más categorías").performClick()
        composeRule.waitForIdle()
    }

    private fun openTheSheet() {
        restoration.setContent {
            EmmTheme {
                AddTransactionScreen(vm = pad, onClose = {}, onSave = {}, onAddNewCategory = requests::add)
            }
        }
        composeRule.waitForIdle()
        tapMore()
    }
}
