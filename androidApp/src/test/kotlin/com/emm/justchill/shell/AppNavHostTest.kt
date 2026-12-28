package com.emm.justchill.shell

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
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
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
class AppNavHostTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var backDispatcher: OnBackPressedDispatcher

    @Test
    fun `Reporte keeps the month it was on after a visit to Cuentas`() {
        openApp()
        composeRule.tab("Reporte").performClick()
        composeRule.tapOnceDrawn(hasText("Agosto") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Jul"))
        composeRule.waitUntilDrawn(hasText("Julio"))

        composeRule.tab("Cuentas").performClick()
        composeRule.tab("Reporte").performClick()

        composeRule.onNodeWithText("Julio").assertIsDisplayed()
    }

    @Test
    fun `Reporte counts a movement saved after its first visit`() {
        openApp()
        composeRule.tab("Reporte").performClick()
        composeRule.tab("Cuentas").performClick()
        saveSpendOf(Money(4_500L))

        composeRule.tab("Reporte").performClick()

        composeRule.waitUntilDrawn(hasText("Sin categoría", substring = true))
    }

    @Test
    fun `the selected tab and what is open over it survive a restore`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.tab("Más").performClick()
        composeRule.onNodeWithText("Deudas").performClick()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.tab("Más").assertIsSelected()
    }

    @Test
    fun `what you pay with opens in its own tab`() {
        openApp()
        composeRule.tab("Más").performClick()

        composeRule.onNodeWithText("Con qué pagas").performClick()

        composeRule.tab("Cuentas").assertIsSelected()
    }

    @Test
    fun `back from a tab returns to Movimientos and leaves the app from there`() {
        openApp()
        composeRule.tab("Reporte").performClick()
        composeRule.tab("Cuentas").performClick()

        composeRule.runOnUiThread { backDispatcher.onBackPressed() }

        composeRule.tab("Movimientos").assertIsSelected()
        composeRule.runOnIdle { assertFalse(backDispatcher.hasEnabledCallbacks()) }
    }

    @Test
    fun `a shortcut opens over the tab it finds and back returns to that tab`() {
        var requestId: Int by mutableIntStateOf(0)
        var shortcut: ShortcutIntent by mutableStateOf(ShortcutIntent())
        composeRule.setContent {
            KoinIsolatedContext(host.app) { AppNavHost(shortcut = shortcut, shortcutRequestId = requestId) }
        }
        composeRule.tab("Cuentas").performClick()

        shortcut = ShortcutIntent(action = ACTION_ADD_TRANSACTION)
        requestId = 1
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.tab("Cuentas").assertIsSelected()
    }

    @Test
    fun `a created category is applied once, so what is picked after it survives a visit to another screen`() {
        runBlocking {
            host.get<CategoryRepository>().create(
                CategoryUpsert(CategoryId("food"), "Comida", "restaurant", "catGraphite", CategoryType.Spend),
            )
        }
        openApp()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        openTheCategoryForm(from = "Comida")
        composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")
        composeRule.onNodeWithText("Crear «Zapatos»").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Cerrar"))
        composeRule.waitUntilDrawn(hasText("Zapatos"))
        composeRule.onNodeWithText("Zapatos").performClick()
        composeRule.onNodeWithText("Comida").performClick()

        openTheCategoryForm(from = "Comida")
        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.onNodeWithText("Comida").assertIsDisplayed()
        composeRule.onNodeWithText("Zapatos").assertDoesNotExist()
    }

    private fun openTheCategoryForm(from: String) {
        composeRule.waitUntilDrawn(hasText(from))
        composeRule.onNodeWithText(from).performClick()
        composeRule.onNodeWithText("Nueva categoría").performClick()
    }

    private fun openApp() {
        composeRule.setContent {
            backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            KoinIsolatedContext(host.app) { AppNavHost() }
        }
    }

    private fun saveSpendOf(amount: Money): Unit = runBlocking {
        val account = AccountUpsert(AccountId("yape"), "Yape")
        host.get<AccountRepository>().create(account)
        host.get<TransactionRepository>().create(
            TransactionId("menu"),
            TransactionInsert(
                type = TransactionType.Spend,
                amount = amount,
                description = "Menú",
                categoryId = null,
                occurredAt = LocalDateTime(2026, Month.AUGUST, 10, 13, 0),
                accountId = account.accountId,
            ),
        )
    }
}
