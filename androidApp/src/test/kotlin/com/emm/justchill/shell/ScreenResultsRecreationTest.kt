package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.feature.transaction.AddTransactionRoute
import com.emm.justchill.feature.transaction.SeeTransactionRoute
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class ScreenResultsRecreationTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val activity = RecreatedOnLanding(composeRule)

    @Test
    fun `a category created from the pad saves what was typed after a recreation before the pad is drawn`() {
        openThePad()
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithContentDescription("Más categorías").performClick()
        composeRule.onNodeWithText("Nueva categoría").performClick()
        composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")

        activity.recreateBeforeDrawing(landing = AddTransactionRoute()) {
            composeRule.onNodeWithText("Crear «Zapatos»").performClick()
        }

        composeRule.waitUntilDrawn(hasText("Guardaste S/\u00A05.00 en Zapatos"))
        monthHeader("Agosto").assertIsDisplayed()
    }

    @Test
    fun `the month of a saved movement is shown after a recreation before the list is drawn`() {
        openThePad()
        saveASpendOfJuly()

        monthHeader("Julio").assertIsDisplayed()
    }

    @Test
    fun `the month of a saved movement is applied once, so the month picked after it stays`() {
        openThePad()
        saveASpendOfJuly()
        monthHeader("Julio").performClick()
        composeRule.onNodeWithText("Ago").performClick()

        composeRule.tab("Cuentas").performClick()
        composeRule.tab("Movimientos").performClick()

        monthHeader("Agosto").assertIsDisplayed()
    }

    private fun saveASpendOfJuly() {
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithContentDescription("Cuándo: hoy").performClick()
        composeRule.onNodeWithContentDescription("Mes anterior").performClick()
        composeRule.onNodeWithText("10").performClick()
        composeRule.onNodeWithText("Confirmar", substring = true).performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Cuándo: 10 jul"))
        activity.recreateBeforeDrawing(landing = SeeTransactionRoute) {
            composeRule.onNodeWithContentDescription("Guardar S/\u00A05.00 en Comida").performClick()
        }
    }

    private fun monthHeader(month: String): SemanticsNodeInteraction =
        composeRule.onNode(hasText(month) and isHeading() and hasClickAction())

    private fun openThePad() {
        runBlocking {
            host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape"))
            host.get<CategoryRepository>().create(
                CategoryUpsert(CategoryId("food"), "Comida", "restaurant", "catGraphite", CategoryType.Spend),
            )
        }
        activity.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasText("Comida"))
    }
}
