package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.shared.Money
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

private const val OVER_THE_CREATE_BUTTON: Float = 0.9f

@RunWith(ParameterizedRobolectricTestRunner::class)
class DiscardedChangeTest(private val gapMillis: Long) {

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
    fun `a movement keeps the amount it had`() {
        composeRule.openFromInicio("Menú")
        composeRule.addAFiveTo("S/\u00A018.00")

        assertTheLedgerStaysAfterLeaving()
    }

    @Test
    fun `a debt keeps the amount it had`() {
        composeRule.openTheDebt()
        composeRule.addAFiveTo("S/\u00A0200.00")

        assertTheLedgerStaysAfterLeaving()
    }

    @Test
    fun `a payment keeps the amount it had`() {
        composeRule.openThePayment()
        composeRule.addAFiveTo("S/\u00A05.00")

        assertTheLedgerStaysAfterLeaving()
    }

    @Test
    fun `a category keeps the name it had`() {
        composeRule.openTheCategory()
        composeRule.typeTheName("Mascotas")

        assertTheLedgerStaysAfterLeaving()
    }

    @Test
    fun `a new category is not created`() {
        composeRule.openANewCategory()
        composeRule.typeTheName("Mascotas")

        assertTheLedgerStaysAfterLeaving(downTheButton = OVER_THE_CREATE_BUTTON)
    }

    @Test
    fun `a movement opened again as soon as it was left is saved`() {
        composeRule.openFromInicio("Menú")
        composeRule.addAFiveTo("S/\u00A018.00")
        composeRule.askToLeave()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(leaveUnsavedButton).performClick()
        tapTheRowUntilItOpensAgain()
        composeRule.mainClock.autoAdvance = true

        composeRule.addAFiveTo("S/\u00A018.00")
        composeRule.onNode(saveChangesButton).performClick()
        composeRule.waitUntilDrawn(hasText("Cambios guardados"))

        assertEquals(Money(18_500L), host.amountOf("menu"))
    }

    private fun tapTheRowUntilItOpensAgain() {
        val row: SemanticsMatcher = movementRow("Menú") and !hasText("Nota")
        val openedAgain: SemanticsMatcher = hasText("S/\u00A018.00") and hasClickAction() and !hasText("Menú")
        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            composeRule.letTheHostWorkFor(gapMillis)
            val rows: SemanticsNodeInteractionCollection = composeRule.onAllNodes(row)
            if (rows.fetchSemanticsNodes().isNotEmpty()) rows.onFirst().performClick()
            composeRule.onAllNodes(openedAgain).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertTheLedgerStaysAfterLeaving(downTheButton: Float = 0.5f) {
        val before: List<Any> = host.ledgerRowsWithoutStamps()
        composeRule.askToLeave()

        composeRule.tapTheSameSpot(leaveUnsavedButton, taps = 4, gapMillis = gapMillis, downTheTarget = downTheButton)

        assertEquals(before, host.ledgerRowsWithoutStamps())
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms")
        fun gaps(): List<Long> = DOUBLE_TAP_GAPS_MILLIS
    }
}
