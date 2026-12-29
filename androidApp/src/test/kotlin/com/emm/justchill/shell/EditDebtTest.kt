package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val UNDO: String = "Deshacer"

@RunWith(RobolectricTestRunner::class)
class EditDebtTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val lentDay: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 3, 9, 0)
    private val rowOfAna: SemanticsMatcher = hasText("Ana") and hasClickAction()
    private val debtRow: SemanticsMatcher = hasText("Pasajes") and hasClickAction() and !hasText("Nota")
    private val paymentRow: SemanticsMatcher = hasText("Te pagó") and hasClickAction()
    private val deleteDebt: SemanticsMatcher = hasContentDescription("Borrar deuda")
    private val deletePayment: SemanticsMatcher = hasContentDescription("Borrar pago")

    @Before
    fun openThePageOfAna() {
        lend(id = "fares", person = "Ana", note = "Pasajes")
        lend(id = "lunch", person = "Ana", note = "Almuerzo")
        lend(id = "luis", person = "Luis", note = "Taxi")
        pay(id = "first", loanId = "fares", cents = 5_000L)
        pay(id = "second", loanId = "luis", cents = 1_000L)
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(rowOfAna)
        composeRule.waitUntilDrawn(debtRow)
        composeRule.waitForIdle()
    }

    @Test
    fun `Deshacer brings the same debt and payments back`() {
        val debtsBefore: List<Loans> = debts()
        val paymentsBefore: List<Loan_payments> = payments()
        open(debtRow, deleteDebt)
        composeRule.onNode(deleteDebt).performClick()
        composeRule.waitUntilDrawn(hasText("Borraste Pasajes, S/\u00A0200.00, y su pago"))
        composeRule.waitUntilGone(debtRow, from = hasText("Almuerzo") and hasClickAction())
        assertEquals(listOf("lunch", "luis"), debts().map(Loans::loanId))
        assertEquals(listOf("second"), payments().map(Loan_payments::paymentId))

        composeRule.tapOnceDrawn(hasText(UNDO))
        composeRule.waitUntilDrawn(debtRow)

        assertEquals(debtsBefore.withoutStamps(), debts().withoutStamps())
        assertEquals(paymentsBefore.withoutPaymentStamps(), payments().withoutPaymentStamps())
    }

    @Test
    fun `Deshacer brings the same payment back`() {
        val paymentsBefore: List<Loan_payments> = payments()
        open(paymentRow, deletePayment)
        composeRule.onNode(deletePayment).performClick()
        composeRule.waitUntilDrawn(hasText("Borraste el pago de S/\u00A050.00 de Pasajes"))
        composeRule.waitUntilGone(paymentRow, from = debtRow)
        assertEquals(listOf("second"), payments().map(Loan_payments::paymentId))

        composeRule.tapOnceDrawn(hasText(UNDO))
        composeRule.waitUntilDrawn(paymentRow)

        assertEquals(paymentsBefore.withoutPaymentStamps(), payments().withoutPaymentStamps())
    }

    @Test
    fun `changing the person moves the debt with its payments and no other`() {
        val paymentsBefore: List<Loan_payments> = payments()
        open(debtRow, deleteDebt)

        composeRule.onNode(hasText("A quién")).performScrollTo().performClick()
        composeRule.tapOnceDrawn(hasText("Luis") and isSelectable())
        composeRule.tapOnceDrawn(hasText("Guardar cambios"))
        composeRule.waitUntilDrawn(hasText("Cambios guardados"))

        val people: Map<String, String> = debts().associate { it.loanId to it.personKey }
        assertEquals(mapOf("fares" to "luis", "lunch" to "ana", "luis" to "luis"), people)
        assertEquals(paymentsBefore, payments())
    }

    @Test
    fun `a payment tapped twice leaves one page to go back from`() {
        listOf(16L, 100L, 180L).forEach { gapMillis: Long ->
            tapTwice(paymentRow, gapMillis)
            composeRule.waitUntilDrawn(deletePayment)

            composeRule.onNode(hasContentDescription("Volver")).performClick()
            composeRule.waitForIdle()

            composeRule.onNode(debtRow).assertIsDisplayed()
        }
    }

    @Test
    fun `a debt deleted elsewhere leaves a page that says so`() {
        open(debtRow, deleteDebt)

        runBlocking { host.get<LoanRepository>().delete(LoanId("fares")) }

        composeRule.waitUntilDrawn(hasText("Esta deuda ya no está"))
        composeRule.onNode(deleteDebt).assertDoesNotExist()
    }

    private fun open(row: SemanticsMatcher, page: SemanticsMatcher) {
        composeRule.onNode(row).performScrollTo().performClick()
        composeRule.waitUntilDrawn(page)
        composeRule.waitForIdle()
    }

    private fun tapTwice(target: SemanticsMatcher, gapMillis: Long) {
        composeRule.onNode(target).performScrollTo()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(target).performClick()
        composeRule.mainClock.advanceTimeBy(gapMillis)
        composeRule.onNode(target).performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    private fun debts(): List<Loans> = listOf("fares", "lunch", "luis").mapNotNull { loanId: String ->
        host.get<JustChillDatabase>().loansQueries.byId(loanId).executeAsOneOrNull()
    }

    private fun payments(): List<Loan_payments> = listOf("fares", "lunch", "luis").flatMap { loanId: String ->
        host.get<JustChillDatabase>().loan_paymentsQueries.byLoan(loanId).executeAsList()
    }

    private fun List<Loans>.withoutStamps(): List<Loans> = map { it.copy(updatedAt = 0L, syncState = "") }

    private fun List<Loan_payments>.withoutPaymentStamps(): List<Loan_payments> =
        map { it.copy(updatedAt = 0L, syncState = "") }

    private fun lend(id: String, person: String, note: String): Unit = runBlocking {
        val _: Loan = host.get<CreateLoanUseCase>()(
            LoanId(id),
            LoanInsert(
                direction = LoanDirection.Lent,
                personName = person,
                principal = Money(20_000L),
                interestBps = 0,
                note = note,
                lentAt = lentDay,
            ),
        )
    }

    private fun pay(id: String, loanId: String, cents: Long): Unit = runBlocking {
        host.get<LoanPaymentRepository>().create(
            LoanPayment(LoanPaymentId(id), LoanId(loanId), Money(cents), PaymentMethod.Cash, lentDay, note = ""),
        )
    }
}
