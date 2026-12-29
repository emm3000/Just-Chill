package com.emm.justchill.feature.category.editcategory

import android.view.inputmethod.InputConnection
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.category.DeleteCategoryUseCase
import com.emm.justchill.core.domain.category.UpdateCategoryUseCase
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.category.FakeCategoryRepository
import com.emm.justchill.feature.category.FakeMovementCountsRepository
import com.emm.justchill.feature.category.PageRule
import com.emm.justchill.feature.category.cursor
import com.emm.justchill.feature.category.field
import com.emm.justchill.feature.category.food
import com.emm.justchill.feature.category.form.CategoryWriteFailure
import com.emm.justchill.feature.category.inOneFrame
import com.emm.justchill.feature.category.nameField
import com.emm.justchill.feature.category.openKeyboard
import com.emm.justchill.feature.category.pressingDone
import com.emm.justchill.feature.category.replacingWith
import com.emm.justchill.feature.category.shownText
import com.emm.justchill.feature.category.tapping
import com.emm.justchill.feature.category.transport
import com.emm.justchill.feature.category.typing
import com.emm.justchill.feature.category.undoTyping
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.toList
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

private const val LEAVE_QUESTION: String = "¿Salir sin guardar?"

@RunWith(RobolectricTestRunner::class)
class EditedNameTypingTest {

    @get:Rule
    val composeRule: PageRule = createAndroidComposeRule<ComponentActivity>()

    private val repository: FakeCategoryRepository = FakeCategoryRepository(food, transport)
    private val effects: MutableList<EditCategoryEffect> = mutableListOf()
    private var viewModel: EditCategoryViewModel = newViewModel()

    @Test
    fun `a name still being composed is stored with its accents`() {
        show()
        composeRule.nameField().performTextReplacement("")
        val keyboard: InputConnection = composeRule.openKeyboard()
        composeRule.runOnUiThread { keyboard.commitText("Se", 1) }
        composeRule.runOnUiThread { keyboard.setComposingText("n", 1) }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { keyboard.setComposingText("ñales de Inés", 1) }
        composeRule.waitForIdle()

        save()

        assertEquals("Señales de Inés", stored())
    }

    @Test
    fun `a name brought back by undo is the one stored`() {
        show()
        composeRule.nameField().performTextReplacement("Cena")
        composeRule.undoTyping()
        assertEquals("Comida", composeRule.nameField().shownText())
        pickRed()

        save()

        assertEquals(food.copy(color = "red"), repository.ledger.value.first())
    }

    @Test
    fun `an undo during a save that fails is what the next save stores`() {
        show()
        composeRule.nameField().performTextReplacement("Cena")
        val held: CompletableDeferred<Unit> = holdAWriteThatFails()
        save()
        composeRule.undoTyping()
        held.complete(Unit)
        letWritesPass()
        assertEquals("Comida", composeRule.nameField().shownText())
        pickRed()

        save()

        assertEquals(food.copy(color = "red"), repository.ledger.value.first())
    }

    @Test
    fun `a save that failed is tried again with the name on the page`() {
        show()
        repository.isWritable = false
        composeRule.nameField().performTextReplacement("Cen")
        save()
        repository.isWritable = true

        composeRule.inOneFrame(composeRule.nameField().typing("a"), saveButton().tapping())

        assertEquals("Cena", stored())
    }

    @Test
    fun `a name does not change while it is being saved`() {
        show()
        repository.writeGate = CompletableDeferred()
        composeRule.nameField().performTextReplacement("Cena")
        save()

        composeRule.nameField().performTextInput("s")

        assertEquals("Cena", composeRule.nameField().shownText())
    }

    @Test
    fun `a letter typed in the frame of the button is stored`() {
        show()
        composeRule.nameField().performTextReplacement("Cen")

        composeRule.inOneFrame(composeRule.nameField().typing("a"), saveButton().tapping())

        assertEquals("Cena", stored())
    }

    @Test
    fun `a letter typed in the frame of the done key is stored`() {
        show()
        composeRule.nameField().performTextReplacement("Cen")

        composeRule.inOneFrame(composeRule.nameField().typing("a"), composeRule.nameField().pressingDone())

        assertEquals("Cena", stored())
    }

    @Test
    fun `a save in the frame of the last letter still says why it was refused`() {
        show()
        composeRule.nameField().performTextReplacement("Transport")

        composeRule.inOneFrame(composeRule.nameField().typing("e"), saveButton().tapping())

        assertEquals(CategoryWriteFailure.NameRepeated, editing().form.saving.failure)
    }

    @Test
    fun `a name being typed comes back with its selection after a recreation`() {
        show()
        composeRule.nameField().performTextReplacement("Cena de Ana")
        composeRule.nameField().performTextInputSelection(TextRange(2, 4))

        recreate()

        assertEquals("Cena de Ana", composeRule.nameField().shownText())
        assertEquals(TextRange(2, 4), composeRule.nameField().cursor())
    }

    @Test
    fun `a name that came back after a recreation is stored as it is shown`() {
        show()
        composeRule.nameField().performTextReplacement("Cena")
        composeRule.waitForIdle()
        recreate()
        val shown: String = composeRule.nameField().shownText()

        save()

        assertEquals("Cena", shown)
        assertEquals(shown, stored())
    }

    @Test
    fun `a category opened again after the process ends is stored as it is shown`() {
        show()
        composeRule.nameField().performTextReplacement("Cena")
        composeRule.nameField().performTextInputSelection(TextRange(2))
        endTheProcess()
        assertEquals("Comida", composeRule.nameField().shownText())
        assertEquals(TextRange(2), composeRule.nameField().cursor())
        pickRed()

        save()

        assertEquals(food.copy(color = "red"), repository.ledger.value.first())
    }

    @Test
    fun `a letter typed in the frame of Back is asked about`() {
        show()

        composeRule.inOneFrame(composeRule.nameField().typing("s"), backButton().tapping())

        composeRule.onNodeWithText(LEAVE_QUESTION).assertIsDisplayed()
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `the back of the system asks about the first letter`() {
        show()
        composeRule.nameField().performTextInput("s")
        composeRule.waitForIdle()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText(LEAVE_QUESTION).assertIsDisplayed()
    }

    @Test
    fun `staying on the page leaves the name without the focus`() {
        show()
        composeRule.nameField().performTextInput("s")
        composeRule.waitForIdle()
        backButton().performClick()

        composeRule.onNodeWithText("Seguir editando").performClick()

        composeRule.onNodeWithText(LEAVE_QUESTION).assertDoesNotExist()
        composeRule.nameField().assertIsNotFocused()
    }

    @Test
    fun `keeping the category leaves the search without the focus`() {
        show()
        composeRule.onNodeWithContentDescription("Buscar un dibujo").performClick()
        composeRule.field("Buscar un dibujo").assertIsFocused()
        composeRule.onNodeWithText("Borrar categoría").performClick()

        composeRule.onNodeWithText("Cancelar").performClick()

        composeRule.onNodeWithText("Cancelar").assertDoesNotExist()
        composeRule.field("Buscar un dibujo").assertIsNotFocused()
    }

    @Test
    fun `a letter typed and deleted leaves without a question`() {
        show()
        composeRule.nameField().performTextInput("s")
        composeRule.nameField().performTextReplacement("Comida")

        backButton().performClick()

        assertLeftWithoutAQuestion()
    }

    @Test
    fun `a letter deleted in the frame of Back leaves without a question`() {
        show()
        composeRule.nameField().performTextInput("s")
        composeRule.waitForIdle()

        composeRule.inOneFrame(composeRule.nameField().replacingWith("Comida"), backButton().tapping())

        assertLeftWithoutAQuestion()
    }

    @Test
    fun `leaving after a save that failed is asked about`() {
        show()
        repository.isWritable = false
        composeRule.nameField().performTextReplacement("Cena")
        save()

        backButton().performClick()

        composeRule.onNodeWithText(LEAVE_QUESTION).assertIsDisplayed()
    }

    @Test
    fun `a rename under an untouched page is shown and stored`() {
        show()

        renameInTheLedger()

        assertEquals("Renombrada", composeRule.nameField().shownText())
        pickRed()
        save()
        assertEquals(food.copy(name = "Renombrada", color = "red"), repository.ledger.value.first())
    }

    @Test
    fun `a rename under an untouched page leaves without a question`() {
        show()
        renameInTheLedger()

        backButton().performClick()

        assertLeftWithoutAQuestion()
    }

    @Test
    fun `a rename under a name being typed keeps what was typed`() {
        show()
        composeRule.nameField().performTextReplacement("Cena")
        composeRule.waitForIdle()

        renameInTheLedger()

        assertEquals("Cena", composeRule.nameField().shownText())
        save()
        assertEquals("Cena", stored())
    }

    @Test
    fun `a letter in the frame of a rename leaves on the page what is stored`() {
        show()
        val typeAnS: () -> Boolean = composeRule.nameField().typing("s")
        composeRule.runOnUiThread {
            repository.ledger.value = listOf(food.copy(name = "Renombrada"), transport)
            typeAnS()
        }
        composeRule.waitForIdle()
        val shown: String = composeRule.nameField().shownText()
        assertEquals(shown, editing().form.name)
        pickRed()

        save()

        assertEquals(shown, stored())
    }

    @Test
    fun `a search closed in the frame of its last letter stays closed`() {
        show()
        composeRule.onNodeWithContentDescription("Buscar un dibujo").performClick()
        composeRule.waitForIdle()

        composeRule.inOneFrame(
            composeRule.field("Buscar un dibujo").typing("p"),
            composeRule.onNodeWithContentDescription("Cerrar la búsqueda").tapping(),
        )

        assertNull(editing().form.iconQuery)
    }

    @Test
    fun `the words of a search do not change while it is being saved`() {
        show()
        repository.writeGate = CompletableDeferred()
        composeRule.nameField().performTextReplacement("Cena")
        composeRule.onNodeWithContentDescription("Buscar un dibujo").performClick()
        composeRule.field("Buscar un dibujo").performTextInput("per")
        save()

        composeRule.field("Buscar un dibujo").performTextInput("ro")

        assertEquals("per", composeRule.field("Buscar un dibujo").shownText())
    }

    @Test
    fun `the words of a search come back after a recreation`() {
        show()
        composeRule.onNodeWithContentDescription("Buscar un dibujo").performClick()
        composeRule.field("Buscar un dibujo").performTextInput("dinosaurio")
        composeRule.waitForIdle()

        recreate()

        assertEquals("dinosaurio", composeRule.field("Buscar un dibujo").shownText())
        composeRule.onNodeWithText("No hay dibujos para «dinosaurio»", substring = true).assertExists()
    }

    private fun newViewModel(): EditCategoryViewModel = EditCategoryViewModel(
        categoryRepository = repository,
        movementCountsRepository = FakeMovementCountsRepository(),
        updateCategory = UpdateCategoryUseCase(repository),
        deleteCategory = DeleteCategoryUseCase(repository),
        categoryId = food.categoryId.value,
    )

    private fun show() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent {
                val state: EditCategoryUiState by viewModel.state.collectAsStateWithLifecycle()
                LaunchedEffect(viewModel) { viewModel.effect.toList(effects) }
                EmmTheme { EditCategoryScreen(state = state, onIntent = viewModel::onIntent) }
            }
        }
        composeRule.waitForIdle()
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        show()
    }

    private fun endTheProcess() {
        viewModel = newViewModel()
        recreate()
    }

    private fun saveButton(): SemanticsNodeInteraction = composeRule.onNodeWithText("Guardar cambios")

    private fun backButton(): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription("Volver")

    private fun save() {
        saveButton().performClick()
        composeRule.waitForIdle()
    }

    private fun renameInTheLedger() {
        repository.ledger.value = listOf(food.copy(name = "Renombrada"), transport)
        composeRule.waitForIdle()
    }

    private fun pickRed() {
        composeRule.onNodeWithContentDescription("Rojo").performClick()
        composeRule.waitForIdle()
    }

    private fun holdAWriteThatFails(): CompletableDeferred<Unit> {
        val held: CompletableDeferred<Unit> = CompletableDeferred()
        repository.isWritable = false
        repository.writeGate = held
        return held
    }

    private fun letWritesPass() {
        composeRule.waitForIdle()
        repository.isWritable = true
    }

    private fun assertLeftWithoutAQuestion() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText(LEAVE_QUESTION).assertDoesNotExist()
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.NavigateBack), effects)
    }

    private fun editing(): EditCategoryPage.Editing = assertIs<EditCategoryPage.Editing>(viewModel.state.value.page)

    private fun stored(): String = repository.ledger.value.first().name
}
