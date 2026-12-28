package com.emm.justchill.feature.loan.addpayment

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.feature.loan.personloans.birthdayLunch
import com.emm.justchill.feature.loan.personloans.concertTickets
import com.emm.justchill.feature.loan.personloans.december
import com.emm.justchill.feature.loan.personloans.lent
import com.emm.justchill.feature.loan.personloans.november
import com.emm.justchill.feature.loan.personloans.paidSneakers
import com.emm.justchill.feature.loan.today
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LARGEST_CENTS: Long = 999_999_999L
private const val CONTROLS_OF_THE_PAD: Int = 17

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class AddPaymentScreenFitTest(private val theme: String, private val isDark: Boolean) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: AddPaymentWindow = AddPaymentWindow(composeRule)

    private val largestDebt: LoanWithPayments =
        lent("largest", LARGEST_CENTS, november(22), note = "Remodelación")

    private val largest: AddPaymentUiState = addPaymentOver(largestDebt, typed = "5000000.55").copy(
        method = PaymentMethod.Transfer,
        date = november(22),
        takenBackTime = LocalTime(9, 0),
    )

    @Before
    fun chooseTheTheme() {
        window.isDark = isDark
    }

    @Test
    fun `every word of the pad is whole in every state`() {
        window.show()

        padStates().forEach { state: AddPaymentUiState ->
            LoanDirection.entries.forEach { direction: LoanDirection ->
                window.state = state.copy(direction = direction)
                composeRule.waitForIdle()

                val where: String = "$theme, $direction, ${state.dateLabel}, ${state.outlook}, ${state.attempt}"
                assertEquals(emptyList(), window.brokenTexts(), where)
                assertEveryControlIsInside(where)
            }
        }
    }

    @Test
    fun `only a long note gives way`() {
        val note: String = "Me lo dio en la mano el sábado"
        window.state = largest.copy(note = note)
        window.show()

        assertEquals(listOf(note), window.brokenTexts(), theme)
    }

    @Test
    fun `two debts are told without scrolling`() {
        window.show()

        listOf("S/\u00A0125.00 a Entradas al concierto", "S/\u00A075.00 a Almuerzo de cumpleaños")
            .forEach { share: String ->
                val node: SemanticsNode = composeRule.onNodeWithText(share).fetchSemanticsNode()
                assertEquals(node.size.height, node.boundsInRoot.height.toInt(), "$share is cut, $theme")
            }
    }

    @Test
    fun `nothing moves when a payment stops fitting`() {
        window.show()
        val before: List<Rect> = fixedControls()

        listOf("245.01", "").forEach { typed: String ->
            window.state = addPaymentOver(concertTickets, birthdayLunch, typed = typed)
            composeRule.waitForIdle()

            assertEquals(before, fixedControls(), "$theme, \"$typed\"")
        }
    }

    @Test
    fun `nothing moves when a save fails`() {
        window.show()
        val before: List<Rect> = fixedControls()

        window.state = window.state.copy(attempt = AddPaymentAttempt.Failed, attemptCount = 1)
        composeRule.waitForIdle()

        assertEquals(before, fixedControls(), theme)
    }

    @Test
    fun `every word of an unreadable pad is whole`() {
        window.state = window.state.copy(owed = OwedLoans.Unread(isRetrying = false))
        window.show()

        assertEquals(emptyList(), window.brokenTexts(), theme)
    }

    @Test
    fun `every word of the sheets is whole`() {
        window.show()

        AddPaymentSheet.entries.forEach { sheet: AddPaymentSheet ->
            window.state = window.state.copy(openSheet = sheet)
            composeRule.waitForIdle()

            assertEquals(emptyList(), window.brokenTexts(), "$theme, $sheet")
        }
    }

    private fun padStates(): List<AddPaymentUiState> = listOf(
        largest,
        largest.copy(typed = TypedAmount("9999999.99")),
        largest.copy(typed = TypedAmount("")),
        largest.copy(date = december(27)),
        largest.copy(date = today.plus(1, DateTimeUnit.DAY)),
        largest.copy(attempt = AddPaymentAttempt.Failed),
        largest.copy(attempt = AddPaymentAttempt.LoansChanged),
        largest.copy(attempt = AddPaymentAttempt.AlreadyNoted(canNoteAnother = true)),
        largest.running(),
        addPaymentOver(largestDebt.paidOneCent(), typed = "9999999.99"),
        addPaymentOver(concertTickets, birthdayLunch),
        addPaymentOver(paidSneakers),
        window.state.copy(owed = OwedLoans.Loading),
        addPaymentOver(concertTickets).copy(personName = "María Fernanda Rodríguez Quispe"),
    )

    private fun LoanWithPayments.paidOneCent(): LoanWithPayments = copy(balance = balance.copy(paidSoFar = Money(1L)))

    private fun fixedControls(): List<Rect> = listOf(
        composeRule.onNodeWithText("Guardar el pago"),
        composeRule.onNodeWithContentDescription("5"),
        composeRule.onNodeWithText("Todo, S/\u00A0245.00"),
        composeRule.onNodeWithContentDescription("Cuándo: hoy"),
    ).map { node: SemanticsNodeInteraction -> node.fetchSemanticsNode().boundsInRoot }

    private fun assertEveryControlIsInside(where: String) {
        val controls: List<SemanticsNode> = composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(controls.size >= CONTROLS_OF_THE_PAD, "only ${controls.size} controls were found, $where")
        controls.forEach { control: SemanticsNode ->
            assertEquals(control.size.height, control.boundsInRoot.height.toInt(), "${control.config} is cut, $where")
            assertEquals(control.size.width, control.boundsInRoot.width.toInt(), "${control.config} is cut, $where")
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("Oscuro", true), arrayOf("Claro", false))
    }
}
