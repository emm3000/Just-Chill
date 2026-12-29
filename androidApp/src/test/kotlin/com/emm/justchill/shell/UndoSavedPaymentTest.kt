package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SAVED: String = "Guardaste S/\u00A0150.00 que te pagó Ana"

@RunWith(RobolectricTestRunner::class)
class UndoSavedPaymentTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val saveButton: SemanticsMatcher = hasText("Guardar el pago") and isEnabled()

    @Test
    fun `a payment covers the oldest debt first`() {
        payOneHundredFifty()

        assertEquals(mapOf("tickets" to 10_000L, "lunch" to 5_000L), paidByDebt())
    }

    @Test
    fun `Deshacer takes back every payment it wrote`() {
        payOneHundredFifty()

        undo()

        assertEquals(mapOf("tickets" to 0L, "lunch" to 0L), paidByDebt())
    }

    @Test
    fun `the pad comes back with what was typed`() {
        payOneHundredFifty()

        undo()

        listOf("S/\u00A0150", "Le faltarían S/\u00A050.00").forEach { spoken: String ->
            composeRule.waitUntilDrawn(hasContentDescription(spoken))
            composeRule.onNodeWithContentDescription(spoken).assertIsDisplayed()
        }
    }

    @Test
    fun `saving again from the pad that came back pays once`() {
        payOneHundredFifty()
        undo()

        composeRule.tapOnceDrawn(saveButton)
        composeRule.waitUntilDrawn(hasText(SAVED))

        assertEquals(mapOf("tickets" to 10_000L, "lunch" to 5_000L), paidByDebt())
    }

    private fun payOneHundredFifty() {
        lendToAna("tickets", LocalDateTime(2025, Month.NOVEMBER, 22, 12, 0))
        lendToAna("lunch", LocalDateTime(2025, Month.DECEMBER, 12, 12, 0))
        composeRule.setContent {
            KoinIsolatedContext(host.app) {
                AppNavHost(shortcut = ShortcutIntent(action = null), shortcutRequestId = 0)
            }
        }
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(hasText("Ana"))
        composeRule.tapOnceDrawn(hasText("Me pagó"))
        composeRule.waitUntilDrawn(hasText("Ana te pagó"))
        listOf("1", "5", "0").forEach { key: String -> composeRule.onNodeWithContentDescription(key).performClick() }
        composeRule.tapOnceDrawn(saveButton)
        composeRule.waitUntilDrawn(hasText(SAVED))
    }

    private fun undo() {
        composeRule.tapOnceDrawn(hasText("Deshacer"))
        composeRule.waitUntilDrawn(hasContentDescription("Ya no está guardado"))
    }

    private fun lendToAna(id: String, lentAt: LocalDateTime): Unit = runBlocking {
        val _: Loan = host.get<CreateLoanUseCase>()(
            LoanId(id),
            LoanInsert(
                direction = LoanDirection.Lent,
                personName = "Ana",
                principal = Money(10_000L),
                interestBps = 0,
                note = id,
                lentAt = lentAt,
            ),
        )
    }

    private fun paidByDebt(): Map<String, Long> = runBlocking {
        host.get<PersonLoansRepository>().loansInBothDirections("ana").first()
            .associate { debt: LoanWithPayments -> debt.balance.loan.id.value to debt.balance.paidSoFar.cents }
    }
}
