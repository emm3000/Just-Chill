package com.emm.justchill.feature.loan.editloan

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.editor.EditorWriting
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.TypedInterest
import com.emm.justchill.feature.loan.concertPage
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import com.emm.justchill.feature.loan.fromRosaPage
import com.emm.justchill.feature.loan.loans.lentToLuis
import com.emm.justchill.feature.loan.today
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SAVE: String = "Guardar cambios"
private const val PUT_BACK: String = "Dejar como estaba"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class EditLoanScreenTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val intents: MutableList<EditLoanIntent> = mutableListOf()
    private val saved: EditLoanPage.Editing = concertPage()
    private val changed: EditLoanPage.Editing = saved.copy(edits = LoanEdits(note = "Otra"))
    private var page: EditLoanPage by mutableStateOf(saved)

    @Test
    fun `each row opens its own sheet`() {
        show()

        listOf("S/\u00A0180.00", "A quién", "Cuándo", "Nota", "Interés").forEach { row: String ->
            composeRule.onNodeWithText(row).performScrollTo().performClick()
        }

        assertEquals(
            listOf(
                EditLoanSheet.Amount,
                EditLoanSheet.Person,
                EditLoanSheet.Day,
                EditLoanSheet.Note,
                EditLoanSheet.Interest,
            ).map { EditLoanIntent.SheetRequested(it) },
            intents.toList(),
        )
    }

    @Test
    fun `the rows tell the debt`() {
        show(saved.copy(edits = LoanEdits(note = "", interest = TypedInterest("10"))))

        listOf("Ana Torres", "Domingo 22 de noviembre", "Sin nota", "10%").forEach { value: String ->
            composeRule.onNodeWithText(value).assertExists()
        }
    }

    @Test
    fun `a debt under what was paid is refused with its words`() {
        val refusals: Map<EditLoanPage.Editing, String> = mapOf(
            saved to "Ana ya te dio S/\u00A055.00. La deuda no puede ser menor",
            fromRosaPage() to "Ya le diste S/\u00A055.00 a Rosa. La deuda no puede ser menor",
        )
        show()

        refusals.forEach { [debt: EditLoanPage.Editing, words: String] ->
            page = debt.copy(edits = LoanEdits(amount = Money(5_499L)))

            composeRule.onNodeWithContentDescription(words).assertIsDisplayed()
            composeRule.onNodeWithText(SAVE).assertIsDisplayed().assertIsNotEnabled()
            composeRule.onNodeWithText(PUT_BACK).assertIsEnabled()
        }
    }

    @Test
    fun `Borrar deletes with one tap`() {
        show()

        composeRule.onNodeWithContentDescription("Borrar deuda").performClick()

        assertEquals(listOf<EditLoanIntent>(EditLoanIntent.DeleteClicked), intents)
    }

    @Test
    fun `the foot is empty until something changes`() {
        show()
        composeRule.onNodeWithText(SAVE).assertDoesNotExist()
        composeRule.onNodeWithText(PUT_BACK).assertDoesNotExist()

        page = changed

        composeRule.onNodeWithText(SAVE).assertIsDisplayed().performClick()
        composeRule.onNodeWithText(PUT_BACK).assertIsDisplayed().performClick()
        assertEquals(
            listOf<EditLoanIntent>(EditLoanIntent.SaveClicked, EditLoanIntent.EditsDiscarded),
            intents,
        )
    }

    @Test
    fun `nothing can be deleted while a save runs`() {
        show(changed)
        composeRule.onNodeWithContentDescription("Borrar deuda").assertIsEnabled()

        page = changed.copy(writing = EditorWriting<LoanOrPaymentWriteFailure>().started(EditorWrite.Save))

        composeRule.onNodeWithContentDescription("Borrar deuda").assertIsNotEnabled()
        composeRule.onNodeWithText(PUT_BACK).assertIsNotEnabled()
    }

    @Test
    fun `a failed save can be tried again`() {
        show(
            changed.copy(
                writing = EditorWriting<LoanOrPaymentWriteFailure>().failedWith(LoanOrPaymentWriteFailure.NotSaved),
            ),
        )

        composeRule.onNodeWithContentDescription("No se guardó. Prueba otra vez").assertIsDisplayed()
        composeRule.onNodeWithText(SAVE).assertIsEnabled()
    }

    @Test
    fun `a failed delete is told at the foot`() {
        show(
            saved.copy(
                writing = EditorWriting<LoanOrPaymentWriteFailure>().failedWith(LoanOrPaymentWriteFailure.NotDeleted),
            ),
        )

        composeRule.onNodeWithContentDescription("No se borró. Prueba otra vez").assertIsDisplayed()
    }

    @Test
    fun `a page with nothing to edit offers no delete`() {
        show()
        composeRule.onNodeWithContentDescription("Borrar deuda").assertIsDisplayed()

        listOf(EditLoanPage.Gone, EditLoanPage.Unreadable(isRetrying = false)).forEach { empty: EditLoanPage ->
            page = empty
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Deuda").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Borrar deuda").assertDoesNotExist()
        }
    }

    @Test
    fun `the way out of what is gone is on the page`() {
        show(EditLoanPage.Gone)

        composeRule.onNodeWithText("Volver").performClick()

        assertEquals(listOf<EditLoanIntent>(EditLoanIntent.BackClicked), intents)
    }

    @Test
    fun `what could not be read is asked for again`() {
        show(EditLoanPage.Unreadable(isRetrying = false))

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<EditLoanIntent>(EditLoanIntent.RetryClicked), intents)
    }

    @Test
    fun `the back of the system asks as the arrow does`() {
        show(changed)

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        assertEquals(List<EditLoanIntent>(2) { EditLoanIntent.BackClicked }, intents)
    }

    @Test
    fun `leaving says what is lost`() {
        show(changed.copy(sheet = EditLoanSheet.LeaveUnsaved))

        composeRule.onNodeWithText("Se pierde lo que cambiaste en esta deuda.").assertIsDisplayed()
        composeRule.onNodeWithText("Salir sin guardar").performClick()

        assertEquals(listOf<EditLoanIntent>(EditLoanIntent.LeaveConfirmed), intents)
    }

    @Test
    fun `an amount being typed survives a recreation`() {
        show(saved.copy(sheet = EditLoanSheet.Amount))
        composeRule.onNodeWithContentDescription("Borrar").performClick()

        composeRule.activityRule.scenario.recreate()
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity -> activity.setContent { Page() } }
        composeRule.onNodeWithText("Listo").performClick()

        assertEquals(listOf<EditLoanIntent>(EditLoanIntent.AmountTyped(Money(cents = 18_000L))), intents)
    }

    @Test
    fun `the person of the debt is the chosen chip`() {
        show(saved.copy(sheet = EditLoanSheet.Person, balances = listOf(lentToLuis)))

        composeRule.onNodeWithText("Los S/\u00A055.00 ya pagados se van con la deuda.").assertIsDisplayed()
        composeRule.onNode(hasText("Ana Torres") and isSelectable()).assertIsSelected()
        composeRule.onNode(hasText("Luis") and isSelectable()).assertIsNotSelected().performClick()
        composeRule.onNodeWithText("Otra persona").performClick()

        assertEquals(
            listOf(
                EditLoanIntent.PersonPicked("Luis"),
                EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson),
            ),
            intents.toList(),
        )
    }

    @Test
    fun `naming the reader is refused beside the name`() {
        show(saved.copy(sheet = EditLoanSheet.OtherPerson, otherPersonName = "Tú", readerRefusals = 1))

        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "Tú no puedes ser la otra persona"),
        ).assertIsDisplayed()
    }

    @Test
    fun `a debt nobody paid moves alone`() {
        show(saved.copy(sheet = EditLoanSheet.Person, payments = emptyList()))

        composeRule.onNodeWithText("¿A quién le prestaste?").assertIsDisplayed()
        composeRule.onNodeWithText("se van con la deuda", substring = true).assertDoesNotExist()
    }

    @Test
    fun `money borrowed asks who lent it`() {
        show(fromRosaPage())
        composeRule.onNodeWithText("Quién te prestó").assertExists()

        page = fromRosaPage().copy(sheet = EditLoanSheet.Person)

        composeRule.onNodeWithText("¿Quién te prestó?").assertIsDisplayed()
    }

    private fun show(shown: EditLoanPage = saved) {
        page = shown
        composeRule.setContent { Page() }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Page() {
        EmmTheme { EditLoanScreen(state = EditLoanUiState(today = today, page = page), onIntent = { intents += it }) }
    }
}
