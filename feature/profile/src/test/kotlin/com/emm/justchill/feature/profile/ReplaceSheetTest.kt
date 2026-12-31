package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.backup.CopyOrigin
import com.emm.justchill.core.domain.shared.backup.preview.LedgerFigures
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.profile.replace.ReplaceStep
import com.emm.justchill.feature.profile.replace.questionOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SAVE_FIRST: String = "Guardar antes en un archivo"

@RunWith(RobolectricTestRunner::class)
class ReplaceSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var sheet: BringCopySheet by mutableStateOf(BringCopySheet.Replace(questionOf()))
    private var taps: List<BringCopyIntent> = emptyList()
    private var updates: Int = 0

    @Test
    fun `each side is heard with its own figures`() {
        render()

        composeRule.onNode(hasText("La copia") and hasText("15 dic, 21:40") and hasText("399") and hasText("4"))
            .assertExists()
        composeRule.onNode(hasText("Este teléfono") and hasText("Ahora") and hasText("412") and hasText("5"))
            .assertExists()
    }

    @Test
    fun `debts are left out only when neither side has one`() {
        render()
        val none = LedgerFigures(movements = 3, debts = 0)
        val one = LedgerFigures(movements = 3, debts = 1)

        sheet = BringCopySheet.Replace(questionOf(phone = one, copy = none))
        composeRule.onNodeWithText("deudas").assertExists()
        composeRule.onNodeWithText("deuda").assertExists()

        sheet = BringCopySheet.Replace(questionOf(phone = none, copy = none))
        composeRule.onAllNodesWithText("movimientos").assertCountEquals(2)
        composeRule.onAllNodesWithText("deudas").assertCountEquals(0)
    }

    @Test
    fun `what could not be read is heard after the two sides and before what is lost`() {
        sheet = BringCopySheet.Replace(questionOf(unreadRowsOfCopy = 3))
        render()

        val unread: Rect = boundsOf("No pudimos leer 3 cosas de esta copia. No vas a traerlas.")
        assertTrue(boundsOf("Este teléfono").bottom <= unread.top)
        assertTrue(unread.bottom <= boundsOf("Nada de lo que tienes aquí", isWhole = false).top)
    }

    @Test
    fun `a copy that was read whole says nothing of it`() {
        render()

        composeRule.onAllNodesWithText("No pudimos leer", substring = true).assertCountEquals(0)
    }

    @Test
    fun `each answer does its own thing`() {
        render()

        composeRule.onNodeWithText(SAVE_FIRST).performScrollTo().performClick()
        composeRule.onNodeWithText("Reemplazar todo").performClick()
        composeRule.onNodeWithText("Cancelar").performClick()

        assertEquals(
            listOf(
                BringCopyIntent.SavePhoneFirstClicked,
                BringCopyIntent.ReplaceConfirmed,
                BringCopyIntent.SheetDismissed,
            ),
            taps,
        )
    }

    @Test
    fun `nothing can be tapped while the ledger is replaced`() {
        render()
        composeRule.onNodeWithText("Cancelar").assertIsEnabled()

        sheet = BringCopySheet.Replace(questionOf().copy(step = ReplaceStep.Replacing))

        composeRule.onNodeWithText("Cancelar").assertIsNotEnabled()
        composeRule.onNodeWithText(SAVE_FIRST).assertHasNoClickAction()
    }

    @Test
    fun `a saved file says so in its row`() {
        sheet = BringCopySheet.Replace(questionOf().copy(hasSavedPhoneFirst = true))
        render()

        composeRule.onNodeWithText("Listo, ya guardaste lo de ahora").assertExists()
    }

    @Test
    fun `a refused file offers another one`() {
        for (reason: RefusedFile in RefusedFile.entries - RefusedFile.FromANewerApp) {
            taps = emptyList()
            sheet = BringCopySheet.FileRefused(reason, CopyOrigin.File)
            if (reason == RefusedFile.entries.first()) render()

            composeRule.onNodeWithText("Elegir otro archivo").performClick()

            assertEquals(listOf<BringCopyIntent>(BringCopyIntent.ChooseFileClicked), taps, "$reason")
        }
    }

    @Test
    fun `a refused copy from Drive goes back to the others`() {
        sheet = BringCopySheet.FileRefused(RefusedFile.Damaged, CopyOrigin.Drive)
        render()

        composeRule.onNodeWithText("Elegir otra copia").performClick()

        assertEquals(listOf<BringCopyIntent>(BringCopyIntent.SheetDismissed), taps)
    }

    @Test
    fun `a copy of a newer app offers the update`() {
        sheet = BringCopySheet.FileRefused(RefusedFile.FromANewerApp, CopyOrigin.File)
        render()

        composeRule.onNodeWithText("Actualizar JustChill").performClick()

        assertEquals(1, updates)
        assertEquals(listOf<BringCopyIntent>(BringCopyIntent.SheetDismissed), taps)
    }

    @Test
    fun `every refusal says the phone did not change`() {
        for (reason: RefusedFile in RefusedFile.entries) {
            assertEquals(true, reason.explanation().endsWith("Lo que tienes en este teléfono no cambió."), "$reason")
        }
    }

    private fun boundsOf(text: String, isWhole: Boolean = true): Rect =
        composeRule.onNodeWithText(text, substring = !isWhole).fetchSemanticsNode().boundsInRoot

    private fun render() {
        composeRule.setContent {
            EmmTheme {
                BringCopyScreen(
                    state = BringCopyUiState(sheet = sheet),
                    isFileOnItsWay = false,
                    onBack = {},
                    onFromDriveClick = {},
                    onFromFileClick = {},
                    onUpdateAppClick = { updates++ },
                    onIntent = { intent: BringCopyIntent -> taps += intent },
                )
            }
        }
    }
}
