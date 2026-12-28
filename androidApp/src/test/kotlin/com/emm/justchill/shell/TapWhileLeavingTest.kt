package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val LOAN_NOTE: String = "Pasajes"

@RunWith(RobolectricTestRunner::class)
class TapWhileLeavingTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val rowOfAna: SemanticsMatcher = hasContentDescription("te debe", substring = true)
    private val paymentButton: SemanticsMatcher = hasText("Me pagó")
    private val rowOfTheLoan: SemanticsMatcher = hasText(LOAN_NOTE) and hasClickAction()
    private val editButton: SemanticsMatcher = hasContentDescription("Editar préstamo")

    @Test
    fun `a payment button tapped twice leaves one page to go back from`() {
        openDeudasWithALoan()
        composeRule.tapOnceDrawn(rowOfAna)

        assertOneBackReturnsTo(paymentButton, wayBack = "Cerrar")
    }

    @Test
    fun `a loan tapped twice on the page of a person leaves one page to go back from`() {
        openDeudasWithALoan()
        composeRule.tapOnceDrawn(rowOfAna)

        assertOneBackReturnsTo(rowOfTheLoan)
    }

    @Test
    fun `a person tapped twice in Deudas leaves one page to go back from`() {
        openDeudasWithALoan()

        assertOneBackReturnsTo(rowOfAna)
    }

    @Test
    fun `the edit button of a loan tapped twice leaves one page to go back from`() {
        openDeudasWithALoan()
        composeRule.tapOnceDrawn(rowOfAna)
        composeRule.tapOnceDrawn(rowOfTheLoan)

        assertOneBackReturnsTo(editButton)
    }

    private fun assertOneBackReturnsTo(target: SemanticsMatcher, wayBack: String = "Volver") {
        listOf(16L, 100L, 180L).forEach { gapMillis: Long ->
            composeRule.waitUntilDrawn(target)
            composeRule.waitForIdle()
            tapTwice(target, gapMillis)
            composeRule.onNode(target).assertDoesNotExist()

            composeRule.onNode(hasContentDescription(wayBack)).performClick()
            composeRule.waitForIdle()

            composeRule.onNode(target).assertIsDisplayed()
        }
    }

    private fun tapTwice(target: SemanticsMatcher, gapMillis: Long) {
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(target).performClick()
        composeRule.mainClock.advanceTimeBy(gapMillis)
        composeRule.onNode(target).performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    private fun openDeudasWithALoan() {
        lendToAna()
        composeRule.setContent {
            KoinIsolatedContext(host.app) {
                AppNavHost(shortcut = ShortcutIntent(action = null), shortcutRequestId = 0)
            }
        }
        composeRule.openDeudas()
    }

    private fun lendToAna(): Unit = runBlocking {
        val _: Loan = host.get<CreateLoanUseCase>()(
            LoanId("loan-ana"),
            LoanInsert(
                direction = LoanDirection.Lent,
                personName = "Ana",
                principal = Money(20_000L),
                interestBps = 0,
                note = LOAN_NOTE,
                lentAt = LocalDateTime(2026, Month.AUGUST, 3, 9, 0),
            ),
        )
    }
}
