package com.emm.justchill.feature.transaction.capture

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class PadSheetsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val exits: MutableList<String> = mutableListOf()

    @Test
    fun `back closes the sheet of the accounts and leaves the pad open`() {
        backClosesOnlyTheSheet(chip = "Con qué: Yape", title = "¿Con qué pagaste?")
    }

    @Test
    fun `back closes the sheet of the day and leaves the pad open`() {
        backClosesOnlyTheSheet(chip = "Cuándo: hoy", title = "¿Cuándo fue?")
    }

    @Test
    fun `back closes the sheet of the note and leaves the pad open`() {
        backClosesOnlyTheSheet(chip = "Agregar una nota", title = "Nota", titlesOfThePad = 1)
    }

    @Test
    fun `back closes the sheet of the categories and leaves the pad open`() {
        backClosesOnlyTheSheet(chip = "Más categorías", title = "¿En qué?")
    }

    @Test
    fun `without an amount the sheet leaves to show what is missing`() {
        openPad()
        composeRule.onNodeWithContentDescription("Más categorías").performClick()

        composeRule.onNodeWithText("Guardar sin categoría").performClick()

        composeRule.onNodeWithText("Guardar sin categoría").assertDoesNotExist()
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.onNodeWithContentDescription("¿Cuánto fue?").assertIsDisplayed()
        assertEquals(emptyList(), exits)
    }

    @Test
    fun `a category picked in the sheet saves`() {
        openPad()
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithContentDescription("Más categorías").performClick()

        composeRule.onNode(hasContentDescription("Guardar S/\u00A05.00 en Transporte") and hasAnyAncestor(isDialog()))
            .performClick()

        composeRule.waitUntil { exits.isNotEmpty() }
        assertEquals(listOf("save"), exits)
    }

    @Test
    fun `the picked account is the one its chip says`() {
        openPad()
        composeRule.onNodeWithContentDescription("Con qué: Yape").performClick()

        composeRule.onNodeWithText("BCP").performClick()

        composeRule.onNodeWithContentDescription("Con qué: BCP").assertIsDisplayed()
    }

    @Test
    fun `the picked day is the one its chip says`() {
        openPad()
        composeRule.onNodeWithContentDescription("Cuándo: hoy").performClick()

        composeRule.onNodeWithText("Ayer").performClick()

        composeRule.onNodeWithContentDescription("Cuándo: ayer").assertIsDisplayed()
    }

    @Test
    fun `a note of spaces is no note`() {
        openPad()
        composeRule.onNodeWithContentDescription("Agregar una nota").performClick()

        composeRule.onNodeWithContentDescription("Nota").performTextInput("   ")
        composeRule.onNodeWithText("Listo").performClick()

        composeRule.onNodeWithContentDescription("Agregar una nota").assertIsDisplayed()
    }

    private fun backClosesOnlyTheSheet(chip: String, title: String, titlesOfThePad: Int = 0) {
        openPad()
        composeRule.onNodeWithContentDescription(chip).performClick()
        assertEquals(titlesOfThePad + 1, countOf(title))

        checkNotNull(ShadowDialog.getLatestDialog()).onBackPressed()
        composeRule.waitForIdle()

        assertEquals(titlesOfThePad, countOf(title))
        composeRule.onNodeWithContentDescription(chip).assertIsDisplayed()
        assertEquals(emptyList(), exits)
    }

    private fun countOf(text: String): Int = composeRule.onAllNodes(hasText(text), useUnmergedTree = true)
        .fetchSemanticsNodes().size

    private fun openPad() {
        val pad: AddTransactionViewModel = PadLedger().openPad()
        composeRule.setContent {
            EmmTheme {
                AddTransactionScreen(vm = pad, onClose = { exits += "close" }, onSave = { exits += "save" })
            }
        }
        composeRule.waitForIdle()
    }
}
