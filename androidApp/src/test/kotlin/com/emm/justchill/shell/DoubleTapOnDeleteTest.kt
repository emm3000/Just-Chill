package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.Transactions
import kotlinx.coroutines.Dispatchers
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import kotlin.test.assertEquals

@RunWith(ParameterizedRobolectricTestRunner::class)
class DoubleTapOnDeleteTest(private val gapMillis: Long) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module { single { LedgerDatabase(database = get(), io = Dispatchers.Unconfined) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }

    @Test
    fun `Deshacer brings back the one movement that was deleted`() {
        composeRule.openFromInicio("Menú")

        assertDeshacerBringsBack(hasContentDescription("Borrar gasto")) { row: Any ->
            row is Transactions
        }
    }

    @Test
    fun `Deshacer brings back the one debt that was deleted`() {
        composeRule.openTheDebt()

        assertDeshacerBringsBack(hasContentDescription("Borrar deuda")) { row: Any ->
            row is Loans ||
                row is Loan_payments
        }
    }

    @Test
    fun `Deshacer brings back the one payment that was deleted`() {
        composeRule.openThePayment()

        assertDeshacerBringsBack(hasContentDescription("Borrar pago")) { row: Any ->
            row is Loan_payments
        }
    }

    @Test
    fun `a category with a new name is only deleted`() {
        val before: List<Any> = host.ledgerRowsWithoutStamps()
        val deleteButton: SemanticsMatcher = hasText("Borrar categoría") and hasClickAction()
        val confirmButton: SemanticsMatcher = deleteButton and hasAnyAncestor(isDialog())
        composeRule.openTheCategory()
        composeRule.typeTheName("Mascotas")
        composeRule.onNode(deleteButton).performClick()
        composeRule.waitUntilDrawn(confirmButton)

        composeRule.tapTheSameSpot(confirmButton, taps = 2, gapMillis = gapMillis)

        assertEquals(before.filterNot { row: Any -> row is Categories }, host.ledgerRowsWithoutStamps())
    }

    private fun assertDeshacerBringsBack(deleteButton: SemanticsMatcher, isDeleted: (Any) -> Boolean) {
        val before: List<Any> = host.ledgerRowsWithoutStamps()
        composeRule.waitUntilDrawn(deleteButton)

        composeRule.doubleTapInPlace(deleteButton, gapMillis)
        val left: List<Any> = host.ledgerRowsWithoutStamps()
        composeRule.tapOnceDrawn(hasText("Deshacer"))
        composeRule.waitForIdle()

        assertEquals(before.filterNot(isDeleted), left)
        assertEquals(before, host.ledgerRowsWithoutStamps())
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms")
        fun gaps(): List<Long> = DOUBLE_TAP_GAPS_MILLIS
    }
}
