package com.emm.justchill

import android.content.Intent
import android.os.Bundle
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.shell.movementRow
import com.emm.justchill.shell.openFromInicio
import com.emm.justchill.shell.openTheSplit
import com.emm.justchill.shell.saveASpend
import com.emm.justchill.shell.splitWith
import com.emm.justchill.shell.tab
import com.emm.justchill.shell.tapOnceDrawn
import com.emm.justchill.shell.waitUntilDrawn
import com.emm.justchill.shell.waitUntilOnInicio
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FIVE_SOLES: String = "S/\u00A05"
private const val SAVE_FIVE: String = "Guardar S/\u00A05.00 en Comida"
private const val SPLIT_DONE: String = "Repartiste S/\u00A018.00. Te deben S/\u00A09.00"

@RunWith(RobolectricTestRunner::class)
class PadLeftInAnotherTabTest {

    @get:Rule(order = 0)
    val graph = InstalledGraphRule()

    @get:Rule(order = 1)
    val composeRule: ComposeTestRule = createEmptyComposeRule()

    private val launcher: Intent =
        Intent(Intent.ACTION_MAIN).setClass(RuntimeEnvironment.getApplication(), MainActivity::class.java)
    private val menuId: TransactionId = TransactionId("menu")
    private val editForm: SemanticsMatcher = hasContentDescription("Borrar gasto")
    private val saveChanges: SemanticsMatcher = hasText("Guardar cambios")
    private lateinit var app: ActivityController<MainActivity>

    @Before
    fun openTheApp() {
        graph.host.saveASpend()
        runBlocking {
            graph.host.get<CategoryRepository>().create(
                CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend),
            )
        }
        app = Robolectric.buildActivity(MainActivity::class.java, launcher).setup()
        composeRule.waitForIdle()
    }

    @After
    fun closeTheApp() = app.close()

    @Test
    fun `Anotar comes back to the pad left over Inicio after a split in Resumen`() {
        leaveFiveOverInicio()

        splitTheMenuFromResumen()
        openThePad()

        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    @Test
    fun `a split in Resumen ends on Inicio and not on the pad left over it`() {
        leaveFiveOverInicio()

        splitTheMenuFromResumen()

        composeRule.tab("Inicio").assertIsSelected()
        composeRule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
    }

    @Test
    fun `the pad left over Inicio closes on Inicio`() {
        leaveFiveOverInicio()
        splitTheMenuFromResumen()
        openThePad()

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.tab("Inicio").assertIsSelected()
        openThePad()
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertDoesNotExist()
    }

    @Test
    fun `the pad left over Inicio comes back when the process ends after the split`() {
        leaveFiveOverInicio()
        splitTheMenuFromResumen()

        endTheProcess()

        composeRule.tab("Inicio").assertIsSelected()
        openThePad()
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    @Test
    fun `the pad left over Inicio comes back when the process ends before the split`() {
        leaveFiveOverInicio()
        openTheMenuFromResumen()

        endTheProcess()

        splitTheMenu()
        openThePad()
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    @Test
    fun `a movement edited over Inicio comes back from its row after a save in Deudas`() {
        leaveTheMenuEditedOverInicio()

        saveFiveFromDeudas()
        composeRule.onNode(editForm).assertDoesNotExist()
        openTheMenuUnderTheBar()

        composeRule.waitUntilDrawn(saveChanges)
    }

    @Test
    fun `back on Inicio comes back to the movement edited over it`() {
        leaveTheMenuEditedOverInicio()
        saveFiveFromDeudas()

        pressBack()

        composeRule.waitUntilDrawn(saveChanges)
    }

    @Test
    fun `a pad reached with back and saved leaves the movement edited over Inicio`() {
        leaveTheMenuEditedOverInicio()
        saveFiveFromDeudas()
        leaveFiveOverInicio()
        splitTheMenuFromResumen()
        pressBack()
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()

        composeRule.tapOnceDrawn(hasContentDescription(SAVE_FIVE))
        composeRule.waitUntilDrawn(hasText("Guardaste S/\u00A05.00 en Comida"))
        openTheMenuUnderTheBar()

        composeRule.waitUntilDrawn(saveChanges)
    }

    @Test
    fun `a movement edited over Inicio and split in Resumen is saved with its new share`() {
        leaveTheMenuEditedOverInicio()
        saveFiveFromDeudas()
        splitTheMenuFromResumen()

        openTheMenuUnderTheBar()
        composeRule.tapOnceDrawn(saveChanges)
        composeRule.waitUntilDrawn(hasText("Cambios guardados"))

        val stored: Transaction = checkNotNull(storedMenu())
        assertEquals(Money(900L), stored.amount)
        assertEquals(CategoryId("food"), stored.categoryId)
    }

    @Test
    fun `a movement edited over Inicio and deleted in Resumen comes back as gone`() {
        leaveTheMenuEditedOverInicio()
        saveFiveFromDeudas()
        openTheMenuFromResumen()
        composeRule.tapOnceDrawn(editForm)
        composeRule.waitUntilDrawn(hasText("Borraste Menú, S/\u00A018.00"))
        composeRule.waitForIdle()
        pressBackUntilInicio()

        pressBack()

        composeRule.waitUntilDrawn(hasText("Este movimiento ya no está"))
        composeRule.onNode(saveChanges).assertDoesNotExist()
        assertEquals(null, storedMenu())
    }

    private fun leaveFiveOverInicio() {
        openThePad()
        typeFive()
        openDeudasFromTheLauncher()
    }

    private fun leaveTheMenuEditedOverInicio() {
        composeRule.openFromInicio("Menú")
        composeRule.waitUntilDrawn(editForm)
        composeRule.onNode(hasText("En qué")).performScrollTo().performClick()
        composeRule.tapOnceDrawn(hasText("Comida") and hasClickAction())
        composeRule.waitUntilDrawn(saveChanges)
        openDeudasFromTheLauncher()
    }

    private fun openTheMenuUnderTheBar() {
        composeRule.waitUntilOnInicio(movementRow("Menú"))
        composeRule.onNode(movementRow("Menú")).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun saveFiveFromDeudas() {
        openThePad()
        typeFive()
        composeRule.tapOnceDrawn(hasContentDescription(SAVE_FIVE))
        composeRule.waitUntilDrawn(hasText("Guardaste S/\u00A05.00 en Comida"))
        composeRule.tab("Inicio").assertIsSelected()
    }

    private fun splitTheMenuFromResumen() {
        openTheMenuFromResumen()
        splitTheMenu()
    }

    private fun openTheMenuFromResumen() {
        composeRule.tab("Resumen").performClick()
        composeRule.tapOnceDrawn(hasText("Sin categoría") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Menú") and hasClickAction())
        composeRule.waitUntilDrawn(editForm)
    }

    private fun splitTheMenu() {
        composeRule.openTheSplit()
        composeRule.splitWith("Ana")
        composeRule.waitUntilDrawn(hasText(SPLIT_DONE))
    }

    private fun openThePad() {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Cerrar"))
    }

    private fun typeFive() {
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    private fun openDeudasFromTheLauncher() {
        app.pause()
        app.newIntent(Intent(launcher).setAction("com.emm.justchill.action.OPEN_LOANS"))
        app.resume()
        composeRule.waitForIdle()
        composeRule.tab("Deudas").assertIsSelected()
    }

    private fun pressBackUntilInicio() {
        pressBack()
        pressBack()
        composeRule.tab("Inicio").assertIsSelected()
    }

    private fun pressBack() {
        composeRule.runOnUiThread { app.get().onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun endTheProcess() {
        val saved = Bundle()
        app.pause().stop().saveInstanceState(saved).destroy()
        app = Robolectric.buildActivity(MainActivity::class.java, launcher).setup(saved)
        composeRule.waitForIdle()
    }

    private fun storedMenu(): Transaction? = runBlocking { graph.host.get<TransactionRepository>().find(menuId) }
}
