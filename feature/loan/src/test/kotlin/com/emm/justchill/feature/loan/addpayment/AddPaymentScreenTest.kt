package com.emm.justchill.feature.loan.addpayment

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.feature.loan.personloans.airportTaxi
import com.emm.justchill.feature.loan.personloans.birthdayLunch
import com.emm.justchill.feature.loan.personloans.concertTickets
import com.emm.justchill.feature.loan.personloans.december
import com.emm.justchill.feature.loan.personloans.lent
import com.emm.justchill.feature.loan.personloans.paidSneakers
import com.emm.justchill.feature.loan.words
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AddPaymentScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: AddPaymentWindow = AddPaymentWindow(composeRule)

    private val isLiveRegion: SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    @Test
    fun `the pad says how much goes to each debt before saving`() {
        window.show()

        listOf("S/\u00A0125.00 a Entradas al concierto", "S/\u00A075.00 a Almuerzo de cumpleaños")
            .forEach { share: String -> composeRule.onNodeWithText(share).assertIsDisplayed() }
    }

    @Test
    fun `a payment for one debt names it`() {
        window.state = addPaymentOver(concertTickets, birthdayLunch, typed = "100")
        window.show()

        composeRule.onNodeWithText("Va a Entradas al concierto").assertIsDisplayed()
    }

    @Test
    fun `a debt with no note is named by its day`() {
        window.state = addPaymentOver(lent("plain", 9_000L, december(3)), typed = "10")
        window.show()

        composeRule.onNodeWithText("Va a la deuda del 3 dic").assertIsDisplayed()
    }

    @Test
    fun `what is left is said by who owes it`() {
        window.show()
        composeRule.onNodeWithContentDescription("Le faltarían S/\u00A045.00").assertIsDisplayed()

        window.state = addPaymentOver(airportTaxi, typed = "10", direction = LoanDirection.Borrowed)

        composeRule.onNodeWithContentDescription("Te faltarían S/\u00A030.00").assertIsDisplayed()
    }

    @Test
    fun `the whole balance says who is settled`() {
        window.state = addPaymentOver(birthdayLunch, typed = "120")
        window.show()
        composeRule.onNodeWithContentDescription("Con esto queda al día").assertIsDisplayed()

        window.state = addPaymentOver(airportTaxi, typed = "40", direction = LoanDirection.Borrowed)

        composeRule.onNodeWithContentDescription("Con esto quedas al día").assertIsDisplayed()
    }

    @Test
    fun `the title says who paid`() {
        window.show()
        composeRule.onNodeWithText("Ana Torres te pagó").assertIsDisplayed()

        window.state = window.state.copy(direction = LoanDirection.Borrowed)

        composeRule.onNodeWithText("Le pagaste a Ana Torres").assertIsDisplayed()
    }

    @Test
    fun `the amount is asked by who paid`() {
        window.state = addPaymentOver(birthdayLunch, typed = "")
        window.show()
        composeRule.onNodeWithContentDescription("¿Cuánto te pagó?").assertIsDisplayed()

        window.state = addPaymentOver(airportTaxi, typed = "", direction = LoanDirection.Borrowed)

        composeRule.onNodeWithContentDescription("¿Cuánto le pagaste?").assertIsDisplayed()
    }

    @Test
    fun `a payment above what is left is read aloud`() {
        window.state = addPaymentOver(birthdayLunch, typed = "120.01")
        window.show()

        composeRule.onNode(hasContentDescription("Es más de lo que te debe: S/\u00A0120.00") and isLiveRegion)
            .assertIsDisplayed()
    }

    @Test
    fun `a payment above what the reader owes says so to them`() {
        window.state = addPaymentOver(airportTaxi, typed = "41", direction = LoanDirection.Borrowed)
        window.show()

        composeRule.onNodeWithContentDescription("Es más de lo que le debes: S/\u00A040.00").assertIsDisplayed()
    }

    @Test
    fun `the refusal is told beside the amount`() {
        window.state = addPaymentOver(birthdayLunch, typed = "121")
        window.show()

        val amount: Rect = composeRule.onNodeWithContentDescription("S/\u00A0121").boundsInRoot()
        val refusal: Rect =
            composeRule.onNodeWithContentDescription("Es más de lo que te debe: S/\u00A0120.00").boundsInRoot()
        assertEquals(amount.bottom, refusal.top)
    }

    @Test
    fun `nobody who is settled is asked for an amount`() {
        window.state = addPaymentOver(paidSneakers, typed = "10")
        window.show()
        composeRule.onNodeWithContentDescription("Ya no te debe nada").assertIsDisplayed()
        composeRule.onNodeWithText("La mitad").assertDoesNotExist()

        window.state = window.state.copy(direction = LoanDirection.Borrowed)

        composeRule.onNodeWithContentDescription("Ya no le debes nada").assertIsDisplayed()
    }

    @Test
    fun `the button saves a payment that fits`() {
        window.show()

        composeRule.onNodeWithText("Guardar el pago").performClick()

        assertEquals(listOf<AddPaymentIntent>(AddPaymentIntent.OnSaveClicked), window.intents)
    }

    @Test
    fun `the button stays but does not save a payment that does not fit`() {
        window.show()
        composeRule.onNodeWithText("Guardar el pago").assertIsEnabled()

        window.state = addPaymentOver(birthdayLunch, typed = "121")

        composeRule.onNodeWithText("Guardar el pago").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun `no key takes a press while the payment is saved`() {
        window.show()
        composeRule.onNodeWithContentDescription("5").assertIsEnabled()

        window.state = window.state.running()

        composeRule.onNodeWithContentDescription("5").assertIsNotEnabled()
    }

    @Test
    fun `each refused try is read aloud`() {
        val told: Map<AddPaymentAttempt, String> = mapOf(
            AddPaymentAttempt.Failed to "No se guardó. Prueba otra vez",
            AddPaymentAttempt.LoansChanged to "Las deudas cambiaron. Mira a dónde va",
            AddPaymentAttempt.AlreadyNoted(canNoteAnother = true) to "Ya lo habías anotado. ¿Es otro pago?",
        )
        window.show()

        told.forEach { [attempt: AddPaymentAttempt, words: String] ->
            window.state = window.state.copy(attempt = attempt)

            composeRule.onNode(hasContentDescription(words) and isLiveRegion).assertIsDisplayed()
        }
    }

    @Test
    fun `a payment taken back says it is no longer saved`() {
        window.state = window.state.copy(takenBackTime = LocalTime(9, 0))
        window.show()

        composeRule.onNodeWithContentDescription("Ya no está guardado").assertIsDisplayed()
    }

    @Test
    fun `the shortcuts type an amount`() {
        window.show()

        composeRule.onNodeWithText("Todo, S/\u00A0245.00").performClick()
        composeRule.onNodeWithContentDescription("La mitad, S/\u00A0122.50").performClick()

        assertEquals(
            listOf(AddPaymentIntent.OnWholeBalancePicked, AddPaymentIntent.OnHalfPicked),
            window.intents.toList(),
        )
    }

    @Test
    fun `each option opens its sheet`() {
        window.show()

        listOf("Cómo: Efectivo", "Cuándo: hoy", "Agregar una nota").forEach { spoken: String ->
            composeRule.onNodeWithContentDescription(spoken).performClick()
        }

        assertEquals(AddPaymentSheet.entries.map(AddPaymentIntent::OnSheetRequested), window.intents.toList())
    }

    @Test
    fun `another way to pay closes its sheet`() {
        window.state = window.state.copy(openSheet = AddPaymentSheet.Method)
        window.show()

        composeRule.onNodeWithText("Transferencia").performClick()

        assertEquals(
            listOf(AddPaymentIntent.OnMethodSelected(PaymentMethod.Transfer), AddPaymentIntent.OnSheetDismissed),
            window.intents.toList(),
        )
    }

    @Test
    fun `debts that cannot be read offer to read them again`() {
        window.state = window.state.copy(owed = OwedLoans.Unread(isRetrying = false))
        window.show()

        composeRule.onNodeWithText("Reintentar").performClick()

        composeRule.onNodeWithText("No pudimos leer cuánto falta pagar").assertIsDisplayed()
        assertEquals(listOf<AddPaymentIntent>(AddPaymentIntent.OnRetryClicked), window.intents)
    }

    private fun SemanticsNodeInteraction.boundsInRoot(): Rect = fetchSemanticsNode().boundsInRoot
}
