package com.emm.justchill.feature.transaction.capture

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.transaction.TransactionType
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1000dp-h1000dp-mdpi")
class CapturePageNoteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<EditTransactionIntent> = mutableListOf()

    @Test
    fun `the keypad makes room for the keyboard while a note is typed`() {
        show(note = "Pan", isNoteFocused = true, isKeyboardOpen = true)

        composeRule.onNodeWithText("7").assertDoesNotExist()
        composeRule.onNodeWithText("Guardar cambios").assertIsDisplayed()
    }

    @Test
    fun `the keypad stays when the keyboard belongs to a sheet`() {
        show(note = "Pan", isNoteFocused = false, isKeyboardOpen = true)

        composeRule.onNodeWithText("7").assertExists()
    }

    @Test
    fun `the keypad stays when the note is typed without an on-screen keyboard`() {
        show(note = "Pan", isNoteFocused = true, isKeyboardOpen = false)

        composeRule.onNodeWithText("7").assertIsDisplayed()
    }

    @Test
    fun `a tap on the note says it has the focus`() {
        show(note = "", isNoteFocused = false, isKeyboardOpen = false)

        composeRule.onNode(hasSetTextAction()).performClick()

        assertEquals(EditTransactionIntent.OnNoteFocusChange(isFocused = true), intents.last())
    }

    @Test
    fun `closing the keyboard leaves the note`() {
        var keyboardHeight: Dp by mutableStateOf(260.dp)
        composeRule.showEditor(
            width = 360,
            height = 728,
            fontScale = 1f,
            keyboardHeight = { keyboardHeight },
            onIntent = { intents += it },
        )
        composeRule.onNode(hasSetTextAction()).performClick()
        intents.clear()

        keyboardHeight = 0.dp
        composeRule.waitForIdle()

        assertEquals(listOf<EditTransactionIntent>(EditTransactionIntent.OnNoteFocusChange(isFocused = false)), intents)
    }

    @Test
    fun `the keyboard's done key leaves the note`() {
        show(note = "Pan", isNoteFocused = true, isKeyboardOpen = true)
        composeRule.onNode(hasSetTextAction()).performClick()
        intents.clear()

        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.waitForIdle()

        assertEquals(listOf<EditTransactionIntent>(EditTransactionIntent.OnNoteFocusChange(isFocused = false)), intents)
    }

    @Test
    fun `a filled note keeps a spoken name`() {
        show(note = "Pan", isNoteFocused = false, isKeyboardOpen = false)

        composeRule.onNode(hasSetTextAction()).assertContentDescriptionEquals("Nota")
    }

    @Test
    fun `a note takes its 120th character`() {
        show(note = "a".repeat(119), isNoteFocused = true, isKeyboardOpen = false)

        composeRule.onNode(hasSetTextAction()).performTextInput("b")

        assertEquals(120, typedNotes().single().length)
    }

    @Test
    fun `a note refuses a 121st character`() {
        show(note = "a".repeat(120), isNoteFocused = true, isKeyboardOpen = false)

        composeRule.onNode(hasSetTextAction()).performTextInput("b")

        assertTrue(typedNotes().isEmpty())
    }

    private fun typedNotes(): List<String> =
        intents.filterIsInstance<EditTransactionIntent.OnDescriptionChange>().map { it.value }

    private fun show(note: String, isNoteFocused: Boolean, isKeyboardOpen: Boolean) {
        val state: EditTransactionUiState =
            savedMovement(TransactionType.Spend).copy(description = note, isNoteFocused = isNoteFocused)
        composeRule.showEditor(
            width = 360,
            height = if (isKeyboardOpen) 308 else 728,
            fontScale = 1f,
            state = { state },
            keyboardHeight = { if (isKeyboardOpen) 260.dp else 0.dp },
            onIntent = { intents += it },
        )
    }
}
