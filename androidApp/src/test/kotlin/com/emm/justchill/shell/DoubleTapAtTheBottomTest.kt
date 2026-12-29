package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.preferences.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import kotlin.test.assertEquals

@RunWith(ParameterizedRobolectricTestRunner::class)
class DoubleTapAtTheBottomTest(private val gapMillis: Long) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(Dispatchers.Unconfined))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a double tap on the save of a split stays on Inicio`() {
        saveTheSplitTwice()

        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `a double tap on the save of a split writes one split`() {
        saveTheSplitTwice()

        assertEquals(1, splitsWithAna())
    }

    @Test
    fun `the save of a split tapped at both ends writes one split`() {
        openASplitWithAna()

        composeRule.tapBothEnds(saveSplitButton, gapMillis)

        assertEquals(1, splitsWithAna())
    }

    @Test
    fun `a double tap on Seguir sin límite stays on Inicio`() {
        host.saveASpend()
        openTheApp()
        val offer: SemanticsMatcher = hasText("Poner un límite") and hasClickAction()
        composeRule.waitUntilOnInicio(offer)
        composeRule.onNode(offer).performClick()
        val withoutLimit: SemanticsMatcher = hasText("Seguir sin límite") and hasClickAction()
        composeRule.waitUntilDrawn(withoutLimit)

        composeRule.doubleTapInPlace(withoutLimit, gapMillis)

        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `a double tap on the first spend types nothing in the pad`() {
        host.get<AppPreferences>().firstLaunchSeen = false
        openTheApp()

        composeRule.doubleTapInPlace(hasText("Anotar mi primer gasto") and hasClickAction(), gapMillis)

        composeRule.onNode(hasContentDescription("Sin monto")).assertIsDisplayed()
    }

    private fun openTheApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }

    private fun splitsWithAna(): Int = runBlocking {
        host.get<PersonPaymentRepository>().loansWithPerson("ana", LoanDirection.Lent).first().balances.size
    }

    private fun saveTheSplitTwice() {
        openASplitWithAna()

        composeRule.doubleTapInPlace(saveSplitButton, gapMillis)
    }

    private fun openASplitWithAna() {
        host.saveASpend()
        openTheApp()
        composeRule.openFromInicio("Menú")
        composeRule.openTheSplit()
        composeRule.addToTheSplit("Ana")
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms")
        fun gaps(): List<Long> = DOUBLE_TAP_GAPS_MILLIS
    }
}
