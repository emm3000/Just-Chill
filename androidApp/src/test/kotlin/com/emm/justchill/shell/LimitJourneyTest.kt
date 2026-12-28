package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.limit.SetMonthlyLimitUseCase
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class LimitJourneyTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a limit set from the offer lands on what is left`() {
        openInicio()
        composeRule.onNodeWithText("Poner un límite").performScrollTo().performClick()

        composeRule.tapOnceDrawn(hasContentDescription("9"))
        composeRule.onNodeWithText("Usar este límite").performClick()

        composeRule.waitUntilDrawn(hasText("Te pasaste", substring = true))
        composeRule.onNodeWithText("Ahora no").assertDoesNotExist()
    }

    @Test
    fun `leaving the pad with no limit keeps the offer`() {
        openInicio()
        composeRule.onNodeWithText("Poner un límite").performScrollTo().performClick()

        composeRule.tapOnceDrawn(hasText("Seguir sin límite"))

        composeRule.waitUntilDrawn(hasText("Ahora no"))
    }

    @Test
    fun `a limit removed from Ajustes comes back to Ajustes with none`() {
        runBlocking { host.get<SetMonthlyLimitUseCase>()(Money(180_000L)) }
        openInicio(answer = "Te quedan")
        composeRule.tab("Más").performClick()
        composeRule.waitUntilDrawn(hasText("S/\u00A01,800"))

        composeRule.onNodeWithText("Límite del mes").performScrollTo().performClick()
        composeRule.tapOnceDrawn(hasText("Quitar el límite"))

        composeRule.waitUntilDrawn(hasText("Sin límite"))
        composeRule.tab("Más").assertIsSelected()
    }

    private fun openInicio(answer: String = "Gastaste") {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilDrawn(hasText(answer, substring = true))
    }
}
