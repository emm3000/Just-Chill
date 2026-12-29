package com.emm.justchill.feature.loan.editloan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.editor.EditorWriting
import com.emm.justchill.feature.loan.TypedInterest
import com.emm.justchill.feature.loan.concertPage
import com.emm.justchill.feature.loan.editor.EditorWindow
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import com.emm.justchill.feature.loan.editor.message
import com.emm.justchill.feature.loan.fromRosaPage
import com.emm.justchill.feature.loan.loans.open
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
class EditLoanFitsTheWindowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: EditorWindow by lazy { EditorWindow(composeRule) }
    private val largest: Loan = concertPage().stored.copy(
        personName = "Maximiliano Huamán Quispe",
        personKey = "maximiliano huamán quispe",
        principal = Money(999_999_999L),
        totalDue = Money(999_999_999L),
        note = "Entradas al concierto del sábado",
    )
    private val changed: EditLoanPage.Editing = concertPage().copy(stored = largest, edits = LoanEdits(note = "Otra"))
    private var page: EditLoanPage by mutableStateOf(changed)

    @Test
    fun `nothing is cut on a debt as it was saved`() {
        show(changed.copy(edits = LoanEdits()))

        window.assertWholeInBothThemes(
            "Deuda",
            "Borrar",
            "S/\u00A09,999,999.99",
            largest.personName,
            "Domingo 22 de noviembre",
            largest.note,
            "Sin interés",
        )
    }

    @Test
    fun `nothing is cut when a debt goes under what was paid`() {
        val below = LoanEdits(amount = Money(5_499L), interest = TypedInterest(""))
        val refusals: Map<EditLoanPage.Editing, String> = mapOf(
            changed to "Maximiliano ya te dio S/\u00A055.00. La deuda no puede ser menor",
            fromRosaPage() to "Ya le diste S/\u00A055.00 a Rosa. La deuda no puede ser menor",
        )
        show(changed)

        refusals.forEach { [debt: EditLoanPage.Editing, words: String] ->
            turnTo(debt.copy(edits = below))

            window.assertWholeInBothThemes(words, SAVE, PUT_BACK)
            composeRule.onNodeWithText(SAVE).assertIsDisplayed()
            composeRule.onNodeWithText(PUT_BACK).assertIsDisplayed()
        }
    }

    @Test
    fun `every word of the sheets is whole`() {
        val words: Map<EditLoanSheet, String> = mapOf(
            EditLoanSheet.Amount to "¿Cuánto fue?",
            EditLoanSheet.Person to "¿A quién le prestaste?",
            EditLoanSheet.OtherPerson to "Nombre",
            EditLoanSheet.Day to "Hoy",
            EditLoanSheet.Note to "Nota",
            EditLoanSheet.Interest to "Listo",
            EditLoanSheet.LeaveUnsaved to "Se pierde lo que cambiaste en esta deuda.",
        )
        show(concertPage())

        EditLoanSheet.entries.forEach { sheet: EditLoanSheet ->
            turnTo(concertPage().copy(sheet = sheet, edits = LoanEdits(interest = TypedInterest("10"))))

            window.assertWholeInBothThemes(words.getValue(sheet), where = "$sheet")
        }
    }

    @Test
    fun `the refusal of the reader is whole under the name`() {
        show(concertPage().copy(sheet = EditLoanSheet.OtherPerson, otherPersonName = "Tú", readerRefusals = 1))

        window.assertWholeInBothThemes("Tú no puedes ser la otra persona", "Listo")
    }

    @Test
    fun `the chips of many people keep their words and their targets`() {
        val known: List<DirectedPersonBalance> =
            listOf("Maximiliano", "Luis", "Rosa Huamán", "Beto").map { open(it, LoanDirection.Lent, cents = 1_000L) }
        show(concertPage().copy(sheet = EditLoanSheet.Person, balances = known))

        window.assertWholeInBothThemes(
            "¿A quién le prestaste?",
            "Los S/\u00A055.00 ya pagados se van con la deuda.",
            "Ana Torres",
            "Maximiliano",
            "Luis",
            "Rosa Huamán",
            "Beto",
            "Otra persona",
        )
        composeRule.onNodeWithText("Otra persona").assertIsDisplayed()
    }

    @Test
    fun `the last chip can be reached among thirty people`() {
        val known: List<DirectedPersonBalance> =
            (1..30).map { open("Persona $it", LoanDirection.Lent, cents = 1_000L) }
        show(concertPage().copy(sheet = EditLoanSheet.Person, balances = known))

        composeRule.onNodeWithText("Otra persona").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("¿A quién le prestaste?").assertIsDisplayed()
    }

    @Test
    fun `every failure of a write is whole over its buttons`() {
        show(changed)

        LoanOrPaymentWriteFailure.entries.forEach { failure: LoanOrPaymentWriteFailure ->
            turnTo(changed.copy(writing = EditorWriting<LoanOrPaymentWriteFailure>().failedWith(failure)))

            window.assertWholeInBothThemes(failure.message(record = "la deuda"), SAVE, PUT_BACK, where = "$failure")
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
        show(EditLoanPage.Loading)
        composeRule.mainClock.advanceTimeBy(LOADING_SHOWS_AFTER_MILLIS)

        window.assertWholeInBothThemes("Deuda")
        composeRule.onNodeWithContentDescription("Cargando").assertIsDisplayed()
    }

    @Test
    fun `nothing is cut on a page with nothing to edit`() {
        show(EditLoanPage.Gone)
        window.assertWholeInBothThemes(
            "Deuda",
            "Esta deuda ya no está",
            "La borraste, o trajiste una copia que no la tenía.",
            "Volver",
        )

        listOf(false, true).forEach { isRetrying: Boolean ->
            turnTo(EditLoanPage.Unreadable(isRetrying))

            window.assertWholeInBothThemes(
                "No pudimos leer esta deuda",
                "Reintentar",
                where = "retrying is $isRetrying",
            )
        }
    }

    private fun show(shown: EditLoanPage) {
        page = shown
        window.show { EditLoanScreen(state = EditLoanUiState(today = today, page = page), onIntent = {}) }
    }

    private fun turnTo(shown: EditLoanPage) {
        page = shown
        composeRule.waitForIdle()
    }
}
