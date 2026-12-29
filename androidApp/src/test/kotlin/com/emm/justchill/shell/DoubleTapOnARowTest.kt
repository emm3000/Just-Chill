package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters

@RunWith(ParameterizedRobolectricTestRunner::class)
class DoubleTapOnARowTest(private val gapMillis: Long) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module { single { LedgerDatabase(database = get(), io = Dispatchers.Unconfined) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val lentDay: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 3, 9, 0)
    private val movement: SemanticsMatcher = hasText("Menú") and hasClickAction()
    private val movementEditor: SemanticsMatcher = hasContentDescription("Borrar gasto")

    @Before
    fun openTheApp() {
        host.saveASpend()
        lendToAnaAndTakeAPayment()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }

    @Test
    fun `a double tap on a debt opens nothing but its editor`() {
        openThePageOfAna()

        assertADoubleTapOpensOnly(hasContentDescription("Borrar deuda"), row = hasText("Pasajes") and hasClickAction())
    }

    @Test
    fun `a double tap on a payment opens nothing but its editor`() {
        openThePageOfAna()

        assertADoubleTapOpensOnly(hasContentDescription("Borrar pago"), row = hasText("Te pagó") and hasClickAction())
    }

    @Test
    fun `a double tap on a movement of Reporte opens nothing but its editor`() {
        composeRule.tab("Resumen").performClick()
        val category: SemanticsMatcher = hasText("Sin categoría") and hasClickAction()
        composeRule.waitUntilDrawn(category)
        composeRule.onNode(category).performScrollTo().performClick()

        assertADoubleTapOpensOnly(movementEditor, row = movement)
    }

    @Test
    fun `a double tap on a movement of Inicio opens nothing but its editor`() {
        composeRule.waitUntilOnInicio(movement)

        assertADoubleTapOpensOnly(movementEditor, row = movement)
    }

    @Test
    fun `a double tap on a movement of Buscar opens nothing but its editor`() {
        composeRule.onNode(hasContentDescription("Buscar")).performClick()
        composeRule.waitUntilDrawn(hasSetTextAction())
        composeRule.onNode(hasSetTextAction()).performTextInput("Menú")

        assertADoubleTapOpensOnly(movementEditor, row = movement and hasContentDescription("Gasto S/\u00A018.00"))
    }

    private fun assertADoubleTapOpensOnly(editor: SemanticsMatcher, row: SemanticsMatcher) {
        composeRule.waitUntilDrawn(row)
        composeRule.onNode(row).performScrollTo()

        composeRule.doubleTapInPlace(row, gapMillis)

        composeRule.onNode(editor).assertIsDisplayed()
        composeRule.onAllNodes(isRoot()).assertCountEquals(1)
    }

    private fun openThePageOfAna() {
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(hasText("Ana") and hasClickAction())
    }

    private fun lendToAnaAndTakeAPayment(): Unit = runBlocking {
        val fares = LoanId("fares")
        val _: Loan = host.get<CreateLoanUseCase>()(
            fares,
            LoanInsert(LoanDirection.Lent, "Ana", Money(20_000L), interestBps = 0, note = "Pasajes", lentAt = lentDay),
        )
        host.get<LoanPaymentRepository>().create(
            LoanPayment(LoanPaymentId("first"), fares, Money(5_000L), PaymentMethod.Cash, lentDay, note = ""),
        )
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms")
        fun gaps(): List<Long> = DOUBLE_TAP_GAPS_MILLIS
    }
}
