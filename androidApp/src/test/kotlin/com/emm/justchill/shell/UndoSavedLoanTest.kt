package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SAVED: String = "Guardaste S/\u00A050.00 que te prestó Beto"
private const val CHIP_OF_BETO: String = "Guardar S/\u00A050.00 que te prestó Beto"
private const val UNDO: String = "Deshacer"
private const val ASKS_AGAIN: String = "Ya no está guardado. ¿Quién te prestó?"

@RunWith(RobolectricTestRunner::class)
class UndoSavedLoanTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val opensThePad: SemanticsMatcher =
        hasText("Anotar una deuda") or hasContentDescription("Anotar una deuda")

    @Test
    fun `a debt to somebody new is saved in its direction`() {
        openApp()
        borrowFromBeto()

        val saved: Loan = debts().single()
        assertEquals("Beto" to LoanDirection.Borrowed, saved.personName to saved.direction)
        assertEquals(Money(5_000L), saved.principal)
        composeRule.onNodeWithContentDescription("Anotar una deuda").assertIsDisplayed()
    }

    @Test
    fun `Deshacer takes the debt back`() {
        openApp()
        borrowFromBeto()
        assertEquals(1, debts().size)

        undo()

        assertEquals(emptyList(), debts())
    }

    @Test
    fun `the pad comes back with what was typed`() {
        openApp()
        borrowFromBeto()

        undo()

        composeRule.onNodeWithText("Me prestaron").assertIsSelected()
        listOf("Nota: Pasajes", CHIP_OF_BETO).forEach { spoken: String ->
            composeRule.onNodeWithContentDescription(spoken).assertIsDisplayed()
        }
    }

    @Test
    fun `saving again from the pad that came back leaves one debt`() {
        openApp()
        borrowFromBeto()
        val first: Loan = debts().single()
        undo()

        composeRule.onNodeWithContentDescription(CHIP_OF_BETO).performClick()
        composeRule.waitUntilDrawn(hasText(SAVED))

        val second: Loan = debts().single()
        assertEquals(first.copy(id = second.id), second)
    }

    private fun borrowFromBeto() {
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(opensThePad)
        composeRule.waitUntilDrawn(hasText("Otra persona"))
        composeRule.onNodeWithText("Me prestaron").performClick()
        listOf("5", "0").forEach { key: String -> composeRule.onNodeWithContentDescription(key).performClick() }
        composeRule.onNodeWithContentDescription("Agregar una nota").performClick()
        composeRule.onNodeWithContentDescription("Nota").performTextInput("Pasajes")
        composeRule.onNodeWithText("Listo").performClick()
        composeRule.tapOnceDrawn(hasText("Otra persona"))
        composeRule.onNodeWithContentDescription("Nombre").performTextInput("Beto")
        composeRule.onNodeWithText("Guardar S/\u00A050.00").performClick()
        composeRule.waitUntilDrawn(hasText(SAVED))
    }

    private fun undo() {
        composeRule.tapOnceDrawn(hasText(UNDO))
        composeRule.waitUntilDrawn(hasText(ASKS_AGAIN))
    }

    private fun debts(): List<Loan> = runBlocking {
        host.get<PersonLoansRepository>().loansInBothDirections("beto").first()
            .map { debt: LoanWithPayments -> debt.balance.loan }
    }

    private fun openApp() {
        composeRule.setContent {
            KoinIsolatedContext(host.app) {
                AppNavHost(shortcut = ShortcutIntent(action = null), shortcutRequestId = 0)
            }
        }
    }
}
