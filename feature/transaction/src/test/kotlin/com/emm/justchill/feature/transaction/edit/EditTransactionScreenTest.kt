package com.emm.justchill.feature.transaction.edit

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.editor.EditorWriting
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.bcp
import com.emm.justchill.feature.transaction.capture.salary
import com.emm.justchill.feature.transaction.capture.transport
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SAVE: String = "Guardar cambios"
private const val PUT_BACK: String = "Dejar como estaba"
private const val SPLIT_QUESTION: String = "¿Pagaste por todos?"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class EditTransactionScreenTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val window: EditorWindow by lazy { EditorWindow(composeRule) }
    private val changed: EditTransactionPage.Editing = lunchPage().copy(edits = MovementEdits(note = "Menú"))
    private val income: Transaction = lunch.copy(type = TransactionType.Income, categoryId = salary.categoryId)

    @Test
    fun `each row opens its own sheet`() {
        window.show()

        listOf("S/\u00A018.00", "En qué", "Con qué", "Cuándo", "Nota").forEach { row: String ->
            composeRule.onNodeWithText(row).performScrollTo().performClick()
        }

        assertEquals(
            listOf(
                EditTransactionSheet.Amount,
                EditTransactionSheet.Category,
                EditTransactionSheet.Account,
                EditTransactionSheet.Day,
                EditTransactionSheet.Note,
            ).map { EditTransactionIntent.SheetRequested(it) },
            window.intents.toList(),
        )
    }

    @Test
    fun `an income changes the words of its page`() {
        window.show(lunchPage(income))

        listOf("Ingreso", "+S/\u00A018.00", "De dónde vino", "Dónde entró").forEach { words: String ->
            composeRule.onNodeWithText(words).assertExists()
        }
        composeRule.onNodeWithContentDescription("Borrar ingreso").assertIsDisplayed()
        composeRule.onNodeWithText(SPLIT_QUESTION).assertDoesNotExist()
    }

    @Test
    fun `what a movement lacks is written`() {
        window.show(lunchPage(lunch.copy(description = "", categoryId = null)))

        composeRule.onNodeWithText("Sin categoría").assertExists()
        composeRule.onNodeWithText("Sin nota").assertExists()
    }

    @Test
    fun `Borrar deletes with one tap`() {
        window.show()

        composeRule.onNodeWithContentDescription("Borrar gasto").performClick()

        assertEquals(listOf<EditTransactionIntent>(EditTransactionIntent.DeleteClicked), window.intents)
    }

    @Test
    fun `the foot is empty until something changes`() {
        window.show()
        composeRule.onNodeWithText(SAVE).assertDoesNotExist()
        composeRule.onNodeWithText(PUT_BACK).assertDoesNotExist()

        window.page = changed

        composeRule.onNodeWithText(SAVE).assertIsDisplayed().performClick()
        composeRule.onNodeWithText(PUT_BACK).assertIsDisplayed().performClick()
        assertEquals(
            listOf<EditTransactionIntent>(EditTransactionIntent.SaveClicked, EditTransactionIntent.EditsDiscarded),
            window.intents,
        )
    }

    @Test
    fun `nothing can be deleted while a save runs`() {
        window.show(changed)
        composeRule.onNodeWithContentDescription("Borrar gasto").assertIsEnabled()

        window.page = changed.copy(writing = EditorWriting<MovementWriteFailure>().started(EditorWrite.Save))

        composeRule.onNodeWithContentDescription("Borrar gasto").assertIsNotEnabled()
        composeRule.onNodeWithText(PUT_BACK).assertIsNotEnabled()
    }

    @Test
    fun `the split waits for the save`() {
        window.show()
        composeRule.onNodeWithText("Repartir").performScrollTo().performClick()

        window.page = changed

        composeRule.onNodeWithText("Repartir").performScrollTo().assertHasClickAction().assertIsNotEnabled()
        composeRule.onNodeWithText("Guarda los cambios y podrás repartirlo.").assertExists()
        assertEquals(1, window.splits)
    }

    @Test
    fun `a failed write is told at the foot`() {
        window.show(
            lunchPage().copy(
                writing = EditorWriting<MovementWriteFailure>().failedWith(MovementWriteFailure.NotDeleted),
            ),
        )
        composeRule.onNodeWithContentDescription("No se borró. Prueba otra vez").assertIsDisplayed()

        window.page = changed.copy(
            writing = EditorWriting<MovementWriteFailure>().failedWith(MovementWriteFailure.NotSaved),
        )

        composeRule.onNodeWithContentDescription("No se guardó. Prueba otra vez").assertIsDisplayed()
    }

    @Test
    fun `a page without a movement offers no delete`() {
        window.show()
        composeRule.onNodeWithContentDescription("Borrar gasto").assertIsDisplayed()

        listOf(EditTransactionPage.Gone, EditTransactionPage.Unreadable(isRetrying = false)).forEach { page ->
            window.page = page
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Movimiento").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Borrar gasto").assertDoesNotExist()
        }
    }

    @Test
    fun `the way out of a gone movement is on the page`() {
        window.show(EditTransactionPage.Gone)

        composeRule.onNodeWithText("Volver").performClick()

        assertEquals(listOf<EditTransactionIntent>(EditTransactionIntent.BackClicked), window.intents)
    }

    @Test
    fun `an unreadable movement is asked for again`() {
        window.show(EditTransactionPage.Unreadable(isRetrying = false))

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<EditTransactionIntent>(EditTransactionIntent.RetryClicked), window.intents)
    }

    @Test
    fun `the back of the system asks as the arrow does`() {
        window.show(changed)

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        assertEquals(List<EditTransactionIntent>(2) { EditTransactionIntent.BackClicked }, window.intents)
    }

    @Test
    fun `leaving says what is lost`() {
        window.show(changed.copy(sheet = EditTransactionSheet.LeaveUnsaved))

        composeRule.onNodeWithText("Se pierde lo que cambiaste en este gasto.").assertIsDisplayed()
        composeRule.onNodeWithText("Salir sin guardar").performClick()

        assertEquals(listOf<EditTransactionIntent>(EditTransactionIntent.LeaveConfirmed), window.intents)
    }

    @Test
    fun `the categories of both types can be picked`() {
        window.show(lunchPage().copy(sheet = EditTransactionSheet.Category))

        composeRule.onNode(chip("Comida")).assertIsSelected()
        composeRule.onNode(chip("Transporte")).assertIsNotSelected()
        composeRule.onNode(chip("Sueldo")).performScrollTo().performClick()

        assertEquals(
            listOf<EditTransactionIntent>(EditTransactionIntent.CategoryPicked(salary.toSelectable())),
            window.intents,
        )
    }

    @Test
    fun `a search looks in both types`() {
        window.show(lunchPage().copy(sheet = EditTransactionSheet.Category))
        composeRule.onNode(chip("Transporte")).assertExists()

        composeRule.onNode(hasSetTextAction()).performTextInput("sueld")

        composeRule.onNode(chip("Sueldo")).assertExists()
        composeRule.onNode(chip("Transporte")).assertDoesNotExist()
    }

    @Test
    fun `a searched name closes the sheet and is created in the type of the page`() {
        window.show(lunchPage(income).copy(sheet = EditTransactionSheet.Category))
        composeRule.onNode(hasSetTextAction()).performTextInput("ventas")

        composeRule.onNodeWithText("Crear «Ventas»").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(NewCategoryRequest(CategoryType.Income, "Ventas", amountToSave = null)), window.requests)
        assertEquals(listOf<EditTransactionIntent>(EditTransactionIntent.SheetDismissed), window.intents)
    }

    @Test
    fun `only a movement with a category can be left without one`() {
        val open: EditTransactionPage.Editing = lunchPage().copy(sheet = EditTransactionSheet.Category)
        window.show(open)
        composeRule.onNodeWithText("Dejar sin categoría").performClick()

        window.page = open.copy(stored = lunch.copy(categoryId = null))
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Dejar sin categoría").assertDoesNotExist()
        assertEquals(listOf<EditTransactionIntent>(EditTransactionIntent.CategoryRemoved), window.intents)
    }

    @Test
    fun `an account is picked in its sheet`() {
        window.show(lunchPage().copy(sheet = EditTransactionSheet.Account))

        composeRule.onNodeWithText("BCP").performClick()

        assertEquals(
            listOf<EditTransactionIntent>(EditTransactionIntent.AccountPicked(bcp.accountId)),
            window.intents,
        )
    }

    @Test
    fun `another account closes the sheet and is added on its own page`() {
        window.show(lunchPage().copy(sheet = EditTransactionSheet.Account))

        composeRule.onNodeWithText("Agregar otra cuenta").performClick()
        composeRule.waitForIdle()

        assertEquals(1, window.accountPages)
        assertEquals(listOf<EditTransactionIntent>(EditTransactionIntent.SheetDismissed), window.intents)
    }

    @Test
    fun `the amount typed in its sheet is the one of the movement`() {
        window.show(lunchPage().copy(sheet = EditTransactionSheet.Amount))

        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithText("Listo").performClick()

        assertEquals(
            listOf<EditTransactionIntent>(EditTransactionIntent.AmountTyped(Money(18_500L))),
            window.intents,
        )
    }

    private fun chip(name: String): SemanticsMatcher = hasText(name) and hasClickAction() and
        !hasText("En qué")
}
