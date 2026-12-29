package com.emm.justchill.feature.loan.editpayment

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.editor.EditorWriting
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.concertPaymentPage
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import com.emm.justchill.feature.loan.toRosaPaymentPage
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
class EditPaymentScreenTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val intents: MutableList<EditPaymentIntent> = mutableListOf()
    private val saved: EditPaymentPage.Editing = concertPaymentPage()
    private val changed: EditPaymentPage.Editing = saved.copy(edits = PaymentEdits(note = "Otra"))
    private var page: EditPaymentPage by mutableStateOf(saved)

    @Test
    fun `each row opens its own sheet`() {
        show()

        listOf("S/\u00A055.00", "Cómo", "Cuándo", "Nota").forEach { row: String ->
            composeRule.onNodeWithText(row).performScrollTo().performClick()
        }

        assertEquals(
            listOf(EditPaymentSheet.Amount, EditPaymentSheet.Method, EditPaymentSheet.Day, EditPaymentSheet.Note)
                .map { EditPaymentIntent.SheetRequested(it) },
            intents.toList(),
        )
    }

    @Test
    fun `the debt of a payment is only told`() {
        show()

        composeRule.onNodeWithText("De qué deuda").assertExists().assertHasNoClickAction()
        composeRule.onNodeWithText("Entradas al concierto").assertExists()
    }

    @Test
    fun `the title says who paid`() {
        show()
        composeRule.onNodeWithText("Ana te pagó").assertIsDisplayed()

        page = toRosaPaymentPage()

        composeRule.onNodeWithText("Le pagaste a Rosa").assertIsDisplayed()
    }

    @Test
    fun `a payment its debt cannot take is refused with its words`() {
        val refusals: Map<EditPaymentPage.Editing, String> = mapOf(
            saved to "En Entradas al concierto caben S/\u00A0180.00. Lo demás, anótalo como otro pago",
            toRosaPaymentPage() to "En la deuda del 12 dic caben S/\u00A0180.00. Lo demás, anótalo como otro pago",
        )
        show()

        refusals.forEach { [payment: EditPaymentPage.Editing, words: String] ->
            page = payment.copy(edits = PaymentEdits(amount = Money(18_001L)))

            composeRule.onNodeWithContentDescription(words).assertIsDisplayed()
            composeRule.onNodeWithText(SAVE).assertIsDisplayed().assertIsNotEnabled()
            composeRule.onNodeWithText(PUT_BACK).assertIsEnabled()
        }
    }

    @Test
    fun `Borrar deletes with one tap`() {
        show()

        composeRule.onNodeWithContentDescription("Borrar pago").performClick()

        assertEquals(listOf<EditPaymentIntent>(EditPaymentIntent.DeleteClicked), intents)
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
            listOf<EditPaymentIntent>(EditPaymentIntent.SaveClicked, EditPaymentIntent.EditsDiscarded),
            intents,
        )
    }

    @Test
    fun `nothing can be deleted while a save runs`() {
        show(changed)
        composeRule.onNodeWithContentDescription("Borrar pago").assertIsEnabled()

        page = changed.copy(writing = EditorWriting<LoanOrPaymentWriteFailure>().started(EditorWrite.Save))

        composeRule.onNodeWithContentDescription("Borrar pago").assertIsNotEnabled()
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
        composeRule.onNodeWithContentDescription("Borrar pago").assertIsDisplayed()

        listOf(EditPaymentPage.Gone, EditPaymentPage.Unreadable(isRetrying = false)).forEach { empty: EditPaymentPage ->
            page = empty
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Pago").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Borrar pago").assertDoesNotExist()
        }
    }

    @Test
    fun `the way out of what is gone is on the page`() {
        show(EditPaymentPage.Gone)

        composeRule.onNodeWithText("Volver").performClick()

        assertEquals(listOf<EditPaymentIntent>(EditPaymentIntent.BackClicked), intents)
    }

    @Test
    fun `what could not be read is asked for again`() {
        show(EditPaymentPage.Unreadable(isRetrying = false))

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<EditPaymentIntent>(EditPaymentIntent.RetryClicked), intents)
    }

    @Test
    fun `the back of the system asks as the arrow does`() {
        show(changed)

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        assertEquals(List<EditPaymentIntent>(2) { EditPaymentIntent.BackClicked }, intents)
    }

    @Test
    fun `leaving says what is lost`() {
        show(changed.copy(sheet = EditPaymentSheet.LeaveUnsaved))

        composeRule.onNodeWithText("Se pierde lo que cambiaste en este pago.").assertIsDisplayed()
        composeRule.onNodeWithText("Salir sin guardar").performClick()

        assertEquals(listOf<EditPaymentIntent>(EditPaymentIntent.LeaveConfirmed), intents)
    }

    @Test
    fun `an amount being typed survives a recreation`() {
        show(saved.copy(sheet = EditPaymentSheet.Amount))
        composeRule.onNodeWithContentDescription("Borrar").performClick()

        composeRule.activityRule.scenario.recreate()
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity -> activity.setContent { Page() } }
        composeRule.onNodeWithText("Listo").performClick()

        assertEquals(listOf<EditPaymentIntent>(EditPaymentIntent.AmountTyped(Money(cents = 5_500L))), intents)
    }

    @Test
    fun `a method is picked in its sheet`() {
        show(saved.copy(sheet = EditPaymentSheet.Method))

        composeRule.onNodeWithText("Transferencia").performClick()

        assertEquals(EditPaymentIntent.MethodPicked(PaymentMethod.Transfer), intents.first())
    }

    private fun show(shown: EditPaymentPage = saved) {
        page = shown
        composeRule.setContent { Page() }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Page() {
        EmmTheme {
            EditPaymentScreen(
                state = EditPaymentUiState(today = today, page = page),
                onIntent = { intents += it },
            )
        }
    }
}
