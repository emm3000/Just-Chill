package com.emm.justchill.feature.transaction.edit

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.editor.EditorWriting
import com.emm.justchill.feature.transaction.capture.food
import com.emm.justchill.feature.transaction.capture.salary
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

private const val SAVE: String = "Guardar cambios"
private const val PUT_BACK: String = "Dejar como estaba"
private const val LOADING_SHOWS_AFTER_MILLIS: Long = 1_000L

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
class EditorFitsTheWindowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: EditorWindow by lazy { EditorWindow(composeRule) }
    private val isBusy: SemanticsMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription)
    private val largest: Transaction = lunch.copy(amount = Money(999_999_999L))
    private val changed: EditTransactionPage.Editing = lunchPage(largest).copy(edits = MovementEdits(note = "Menú"))

    @Test
    fun `nothing is cut on a spend`() {
        window.show(lunchPage(largest))

        window.inBothThemes {
            assertWholeInOrder(
                "S/\u00A09,999,999.99",
                "Comida",
                "Yape",
                "Sábado 5 de diciembre",
                "Almuerzo",
                "¿Pagaste por todos?",
                "Repártelo y sabrás quién te debe.",
                "Repartir",
            )
            listOf("Gasto", "Borrar").forEach(window::assertWhole)
        }
    }

    @Test
    fun `nothing is cut on an income`() {
        val paid: Transaction = largest.copy(type = TransactionType.Income, categoryId = salary.categoryId)
        window.show(lunchPage(paid))

        window.inBothThemes {
            assertWholeInOrder("+S/\u00A09,999,999.99", "De dónde vino", "Sueldo", "Dónde entró")
            listOf("Ingreso", "Borrar").forEach(window::assertWhole)
        }
    }

    @Test
    fun `nothing is cut with changes`() {
        window.show(changed)

        window.inBothThemes {
            assertWholeInOrder("Menú", "Guarda los cambios y podrás repartirlo.")
            listOf(SAVE, PUT_BACK).forEach { button: String ->
                window.assertWhole(button)
                window.assertIsATarget(button, composeRule.onNodeWithText(button))
            }
            window.assertIsATarget("Borrar", composeRule.onNodeWithContentDescription("Borrar gasto"))
        }
    }

    @Test
    fun `nothing is cut when a write fails`() {
        MovementWriteFailure.entries.forEach { failure: MovementWriteFailure ->
            if (failure == MovementWriteFailure.entries.first()) window.show(changed)
            window.page = changed.copy(writing = EditorWriting<MovementWriteFailure>().failedWith(failure))

            window.inBothThemes { listOf(failure.message, SAVE, PUT_BACK).forEach(window::assertWhole) }
        }
    }

    @Test
    fun `the page says it is loading under a whole title`() {
        composeRule.mainClock.autoAdvance = false
        window.show(EditTransactionPage.Loading)
        composeRule.mainClock.advanceTimeBy(LOADING_SHOWS_AFTER_MILLIS)

        window.inBothThemes {
            window.assertWhole("Movimiento")
            composeRule.onNodeWithContentDescription("Cargando").assertIsDisplayed()
        }
    }

    @Test
    fun `the save button is whole while it saves`() {
        window.show(changed.copy(writing = EditorWriting<MovementWriteFailure>().started(EditorWrite.Save)))

        window.inBothThemes {
            composeRule.onNode(isBusy).assert(hasText(SAVE))
            window.assertWhole(SAVE)
            window.assertIsATarget(SAVE, composeRule.onNodeWithText(SAVE))
        }
    }

    @Test
    fun `Reintentar is whole while it retries`() {
        window.show(EditTransactionPage.Unreadable(isRetrying = true))

        window.inBothThemes {
            composeRule.onNode(isBusy).assert(hasText("Reintentar"))
            window.assertWhole("Reintentar")
            window.assertIsATarget("Reintentar", composeRule.onNodeWithText("Reintentar"))
        }
    }

    @Test
    fun `nothing is cut on a page without a movement`() {
        window.show(EditTransactionPage.Gone)
        window.inBothThemes {
            listOf("Movimiento", "Este movimiento ya no está", "Volver").forEach(window::assertWhole)
            window.assertWhole("Lo borraste, o trajiste una copia que no lo tenía.")
        }

        window.page = EditTransactionPage.Unreadable(isRetrying = false)

        window.inBothThemes { listOf("No pudimos leer este movimiento", "Reintentar").forEach(window::assertWhole) }
    }

    @Test
    fun `nothing is cut when leaving is asked`() {
        window.show(changed.copy(sheet = EditTransactionSheet.LeaveUnsaved))

        window.inBothThemes {
            listOf(
                "¿Salir sin guardar?",
                "Se pierde lo que cambiaste en este gasto.",
                "Salir sin guardar",
                "Seguir editando",
            ).forEach(window::assertWhole)
        }
    }

    @Test
    fun `nothing is cut among thirty categories`() {
        val names: List<String> = listOf("Supermercado", "Servicios básicos") + (3..30).map { "Gasto $it" }
        val spends: List<Category> = names.map { name: String ->
            Category(CategoryId(name), name, "food", "orange", CategoryType.Spend)
        }
        window.show(lunchPage(categories = spends + food + salary).copy(sheet = EditTransactionSheet.Category))

        window.inBothThemes {
            listOf("¿En qué fue?", "Dejar sin categoría").forEach(window::assertWhole)
            assertWholeInOrder("Gastos", *names.toTypedArray(), "Nueva", "Ingresos", "Sueldo")
            window.assertIsATarget("Dejar sin categoría", composeRule.onNodeWithText("Dejar sin categoría"))
        }
    }

    @Test
    fun `every action of the categories keeps its target over the keyboard`() {
        val spends: List<Category> = (1..30).map { number: Int ->
            Category(CategoryId("$number"), "Gasto $number", "food", "orange", CategoryType.Spend)
        }
        window.show(lunchPage(categories = spends + food + salary).copy(sheet = EditTransactionSheet.Category))
        window.openKeyboard()

        window.inBothThemes {
            val newCategory: SemanticsNodeInteraction = composeRule.onNodeWithContentDescription("Nueva categoría")
            window.assertIsATarget("the search", composeRule.onNode(hasSetTextAction()))
            window.assertIsATarget("Nueva", newCategory.performScrollTo())
            window.assertIsATarget("Dejar sin categoría", composeRule.onNodeWithText("Dejar sin categoría"))
        }
    }

    @Test
    fun `nothing is cut among the accounts`() {
        window.show(lunchPage().copy(sheet = EditTransactionSheet.Account))

        window.inBothThemes {
            listOf("¿Con qué pagaste?", "BCP", "Agregar otra cuenta").forEach(window::assertWhole)
        }
    }

    private fun assertWholeInOrder(vararg texts: String) {
        texts.forEach { text: String ->
            composeRule.onNodeWithText(text, useUnmergedTree = true).performScrollTo()
            window.assertWhole(text)
        }
    }
}
