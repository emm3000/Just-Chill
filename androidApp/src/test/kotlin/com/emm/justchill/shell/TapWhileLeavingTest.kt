package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.database.LedgerDatabase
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
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val LOAN_NOTE: String = "Pasajes"

@RunWith(RobolectricTestRunner::class)
class TapWhileLeavingTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module { single { LedgerDatabase(database = get(), io = ledgerIo) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val rowOfAna: SemanticsMatcher = hasContentDescription("te debe", substring = true)
    private val paymentButton: SemanticsMatcher = hasText("Me pagó")
    private val rowOfTheLoan: SemanticsMatcher = hasText(LOAN_NOTE) and hasClickAction() and !hasText("Nota")

    @Test
    fun `a payment button tapped twice leaves one page to go back from`() {
        openDeudasWithALoan()
        composeRule.tapOnceDrawn(rowOfAna)

        composeRule.assertOneBackReturnsTo(paymentButton, ledgerIo, wayBack = "Cerrar")
    }

    @Test
    fun `a loan tapped twice on the page of a person leaves one page to go back from`() {
        openDeudasWithALoan()
        composeRule.tapOnceDrawn(rowOfAna)

        composeRule.assertOneBackReturnsTo(rowOfTheLoan, ledgerIo)
    }

    @Test
    fun `a person tapped twice in Deudas leaves one page to go back from`() {
        openDeudasWithALoan()

        composeRule.assertOneBackReturnsTo(rowOfAna, ledgerIo)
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
