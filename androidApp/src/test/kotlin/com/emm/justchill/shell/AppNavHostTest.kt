package com.emm.justchill.shell

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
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
    fun `Resumen keeps the month it was on after a visit to Deudas`() {
        host.saveASpend(Month.JULY)
        openApp()
        composeRule.tab("Resumen").performClick()
        composeRule.tapOnceDrawn(hasText("Agosto") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Jul"))
        composeRule.waitUntilDrawn(hasText("Julio"))

        composeRule.tab("Deudas").performClick()
        composeRule.tab("Resumen").performClick()

        composeRule.onNodeWithText("Julio").assertIsDisplayed()
    }

    @Test
    fun `Resumen counts a movement saved after its first visit`() {
        openApp()
        composeRule.tab("Resumen").performClick()
        composeRule.tab("Deudas").performClick()
        saveSpendOf(Money(4_500L))

        composeRule.tab("Resumen").performClick()

        composeRule.waitUntilDrawn(hasText("Sin categoría", substring = true))
    }

    @Test
    fun `the selected tab and what is open over it survive a restore`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openDeudas()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.tab("Deudas").assertIsSelected()
    }

    @Test
    fun `what you pay with opens over Ajustes and goes back to it`() {
        openApp()
        composeRule.openAjustes()
        composeRule.onNodeWithText("Con qué pagas").performClick()
        composeRule.onNodeWithText("Tu mes").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.onNodeWithText("Tu mes").assertIsDisplayed()
    }

    @Test
    fun `Anotar pressed twice opens one pad`() {
        openApp()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performTouchInput { doubleClick() }

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `a page opened over a place hides the bar`() {
        openApp()
        composeRule.tab("Inicio").assertIsDisplayed()

        composeRule.openAjustes()

        composeRule.tab("Inicio").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Anotar movimiento").assertDoesNotExist()
    }

    @Test
    fun `back from a tab returns to Inicio and leaves the app from there`() {
        openApp()
        composeRule.tab("Resumen").performClick()
        composeRule.tab("Deudas").performClick()

        composeRule.runOnUiThread { backDispatcher.onBackPressed() }

        composeRule.tab("Inicio").assertIsSelected()
        composeRule.runOnIdle { assertFalse(backDispatcher.hasEnabledCallbacks()) }
    }

    @Test
    fun `a shortcut opens over the tab it finds and back returns to that tab`() {
        var requestId: Int by mutableIntStateOf(0)
        var shortcut: ShortcutIntent by mutableStateOf(ShortcutIntent())
        composeRule.setContent {
            KoinIsolatedContext(host.app) { AppNavHost(shortcut = shortcut, shortcutRequestId = requestId) }
        }
        composeRule.tab("Deudas").performClick()

        shortcut = ShortcutIntent(action = ACTION_ADD_TRANSACTION)
        requestId = 1
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.tab("Deudas").assertIsSelected()
    }

    @Test
    fun `a created category is applied once, so a later visit to its form saves nothing`() {
        runBlocking { host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape")) }
        openApp()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        openTheCategoryForm()
        composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")
        composeRule.onNodeWithText("Crear «Zapatos»").performClick()
        composeRule.tapOnceDrawn(hasContentDescription("5"))

        openTheCategoryForm()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.tapOnceDrawn(hasContentDescription("Más categorías"))

        val chipInMore: SemanticsMatcher =
            hasContentDescription("Guardar S/\u00A05.00 en Zapatos") and hasAnyAncestor(isDialog())
        composeRule.waitUntilDrawn(chipInMore)
        composeRule.onNode(chipInMore).assertIsDisplayed()
    }

    private fun openTheCategoryForm() {
        composeRule.tapOnceDrawn(hasContentDescription("Más categorías"))
        composeRule.onNodeWithContentDescription("Nueva categoría").performScrollTo().performClick()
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
