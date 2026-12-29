package com.emm.justchill.feature.loan.editpayment

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.editor.EditorWriting
import com.emm.justchill.feature.loan.concertPaymentPage
import com.emm.justchill.feature.loan.editor.EditorWindow
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import com.emm.justchill.feature.loan.editor.message
import com.emm.justchill.feature.loan.toRosaPaymentPage
import com.emm.justchill.feature.loan.today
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
class EditPaymentFitsTheWindowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: EditorWindow by lazy { EditorWindow(composeRule) }
    private val largest: LoanPayment = concertPaymentPage().stored.copy(amount = Money(999_999_999L))
    private val changed: EditPaymentPage.Editing = concertPaymentPage().run {
        copy(
            stored = largest,
            loan = loan.copy(
                personName = "Maximiliano Huamán",
                principal = Money(999_999_999L),
                totalDue = Money(999_999_999L),
                note = "Entradas al concierto del sábado",
            ),
            edits = PaymentEdits(note = "Otra"),
        )
    }
    private var page: EditPaymentPage by mutableStateOf(changed)

    @Test
    fun `nothing is cut on a payment as it was saved`() {
        show(changed.copy(edits = PaymentEdits()))

        window.assertWholeInBothThemes(
            "Maximiliano te pagó",
            "Borrar",
            "S/\u00A09,999,999.99",
            "Efectivo",
            "Domingo 20 de diciembre",
            "Sin nota",
        )
    }

    @Test
    fun `nothing is cut on a payment the reader made`() {
        val toRosa: EditPaymentPage.Editing = toRosaPaymentPage()
        show(toRosa.copy(loan = toRosa.loan.copy(personName = "Maximiliano Huamán")))

        window.assertWholeInBothThemes("Le pagaste a Maximiliano", "Borrar", "Deuda del 12 dic")
    }

    @Test
    fun `nothing is cut when a payment does not fit`() {
        val words: String = "En la deuda del 12 dic caben S/\u00A0180.00. Lo demás, anótalo como otro pago"
        show(toRosaPaymentPage().copy(edits = PaymentEdits(amount = Money(999_999_999L))))

        window.assertWholeInBothThemes(words, SAVE, PUT_BACK)
        composeRule.onNodeWithText(SAVE).assertIsDisplayed()
        composeRule.onNodeWithText(PUT_BACK).assertIsDisplayed()
    }

    @Test
    fun `every word of the sheets is whole`() {
        val words: Map<EditPaymentSheet, String> = mapOf(
            EditPaymentSheet.Amount to "¿Cuánto fue?",
            EditPaymentSheet.Method to "¿Cómo se pagó?",
            EditPaymentSheet.Day to "Hoy",
            EditPaymentSheet.Note to "Nota",
            EditPaymentSheet.LeaveUnsaved to "Se pierde lo que cambiaste en este pago.",
        )
        show(concertPaymentPage())

        EditPaymentSheet.entries.forEach { sheet: EditPaymentSheet ->
            turnTo(concertPaymentPage().copy(sheet = sheet))

            window.assertWholeInBothThemes(words.getValue(sheet), where = "$sheet")
        }
    }

    @Test
    fun `every failure of a write is whole over its buttons`() {
        show(changed)

        LoanOrPaymentWriteFailure.entries.forEach { failure: LoanOrPaymentWriteFailure ->
            turnTo(changed.copy(writing = EditorWriting<LoanOrPaymentWriteFailure>().failedWith(failure)))

            window.assertWholeInBothThemes(failure.message(record = "el pago"), SAVE, PUT_BACK, where = "$failure")
            composeRule.onNodeWithText(SAVE).assertIsDisplayed()
            composeRule.onNodeWithText(PUT_BACK).assertIsDisplayed()
        }
    }

    @Test
    fun `the save button is whole while it saves`() {
        show(changed.copy(writing = EditorWriting<LoanOrPaymentWriteFailure>().started(EditorWrite.Save)))

        window.assertWholeInBothThemes(SAVE, PUT_BACK)
    }

    @Test
    fun `the page says it is loading under a whole title`() {
        composeRule.mainClock.autoAdvance = false
        show(EditPaymentPage.Loading)
        composeRule.mainClock.advanceTimeBy(LOADING_SHOWS_AFTER_MILLIS)

        window.assertWholeInBothThemes("Pago")
        composeRule.onNodeWithContentDescription("Cargando").assertIsDisplayed()
    }

    @Test
    fun `nothing is cut on a page with nothing to edit`() {
        show(EditPaymentPage.Gone)
        window.assertWholeInBothThemes(
            "Pago",
            "Este pago ya no está",
            "Lo borraste, o trajiste una copia que no lo tenía.",
            "Volver",
        )

        listOf(false, true).forEach { isRetrying: Boolean ->
            turnTo(EditPaymentPage.Unreadable(isRetrying))

            window.assertWholeInBothThemes("No pudimos leer este pago", "Reintentar", where = "retrying is $isRetrying")
        }
    }

    private fun show(shown: EditPaymentPage) {
        page = shown
        window.show { EditPaymentScreen(state = EditPaymentUiState(today = today, page = page), onIntent = {}) }
    }

    private fun turnTo(shown: EditPaymentPage) {
        page = shown
        composeRule.waitForIdle()
    }
}
