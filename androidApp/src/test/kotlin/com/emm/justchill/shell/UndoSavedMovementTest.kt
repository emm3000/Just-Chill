package com.emm.justchill.shell

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.backup.replaceAllWith
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

private const val SAVED: String = "Guardaste S/\u00A018.00 en Comida"
private const val UNDO: String = "Deshacer"
private const val ASKS_AGAIN: String = "Ya no está guardado. ¿En qué fue?"
private const val PAD_CHIP: String = "Guardar S/\u00A018.00 en Comida"

@RunWith(RobolectricTestRunner::class)
class UndoSavedMovementTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    @Before
    fun fillTheLedger(): Unit = runBlocking {
        host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape", AccountType.Wallet))
        host.get<AccountRepository>().create(AccountUpsert(AccountId("bcp"), "BCP", AccountType.Bank))
        val food = CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)
        host.get<CategoryRepository>().create(food)
        host.get<CategoryRepository>().create(food.copy(categoryId = CategoryId("bus"), name = "Transporte"))
    }

    @Test
    fun `Deshacer takes the movement back`() {
        openApp()
        saveTheMenu()
        assertEquals(1, movements().size)

        undo()

        assertEquals(emptyList(), movements())
    }

    @Test
    fun `the pad comes back with what was typed`() {
        openApp()
        saveTheMenu()

        undo()

        listOf("Con qué: BCP", "Cuándo: ayer", "Nota: Menú", PAD_CHIP).forEach { spoken: String ->
            composeRule.onNodeWithContentDescription(spoken).assertIsDisplayed()
        }
    }

    @Test
    fun `saving again from the pad that came back leaves one movement with an id of its own`() {
        openApp()
        saveTheMenu()
        val first: Transaction = movements().single()
        undo()

        composeRule.onNodeWithContentDescription("Guardar S/\u00A018.00 en Transporte").performClick()
        composeRule.waitUntilDrawn(hasText("Guardaste S/\u00A018.00 en Transporte"))

        val second: Transaction = movements().single()
        assertNotEquals(first.transactionId, second.transactionId)
        assertEquals(first.copy(transactionId = second.transactionId, categoryId = CategoryId("bus")), second)
    }

    @Test
    fun `the same draft can be taken back twice`() {
        openApp()
        saveTheMenu()
        undo()
        composeRule.onNodeWithContentDescription(PAD_CHIP).performClick()

        undo()

        assertEquals(emptyList(), movements())
    }

    @Test
    fun `after a second save Deshacer takes back only that one`() {
        openApp()
        saveTheMenu()
        openThePad()
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithContentDescription("Guardar S/\u00A05.00 en Transporte").performClick()
        composeRule.waitUntilDrawn(hasText("Guardaste S/\u00A05.00 en Transporte"))

        undo()

        assertEquals(listOf(Money(1_800L)), movements().map(Transaction::amount))
    }

    @Test
    fun `closing the pad that came back over another tab returns to that tab`() {
        openApp()
        saveTheMenu()
        composeRule.tab("Deudas").performClick()

        undo()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.tab("Deudas").assertIsSelected()
    }

    @Test
    fun `the pad comes back when the activity was recreated under the notice`() {
        openApp()
        saveTheMenu()

        composeRule.activityRule.scenario.recreate()
        openApp()
        undo()

        composeRule.onNodeWithContentDescription("Nota: Menú").assertIsDisplayed()
        assertEquals(emptyList(), movements())
    }

    @Test
    fun `a movement edited after its save is no longer offered back`() {
        openApp()
        saveTheMenu()
        val saved: Transaction = movements().single()

        runBlocking { host.get<TransactionRepository>().update(saved.transactionId, saved.withAmount(Money(1_900L))) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(UNDO).assertDoesNotExist()
        assertEquals(Money(1_900L), movements().single().amount)
    }

    @Test
    fun `a movement deleted after its save is no longer offered back`() {
        openApp()
        saveTheMenu()

        runBlocking { host.get<TransactionUndoRepository>().deleteWithUndo(movements().single().transactionId) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(UNDO).assertDoesNotExist()
    }

    @Test
    fun `a movement written again by a restore is no longer offered back`() {
        openApp()
        saveTheMenu()

        runBlocking {
            val copy: LocalSnapshot = host.get<SnapshotStore>().export()
            host.get<SnapshotStore>().replaceAllWith(copy)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(UNDO).assertDoesNotExist()
        assertEquals(1, movements().size)
    }

    private fun saveTheMenu() {
        openThePad()
        composeRule.onNodeWithContentDescription("1").performClick()
        composeRule.onNodeWithContentDescription("8").performClick()
        composeRule.onNodeWithContentDescription("Con qué: Yape").performClick()
        composeRule.onNodeWithText("BCP").performClick()
        composeRule.onNodeWithContentDescription("Cuándo: hoy").performClick()
        composeRule.onNodeWithText("Ayer").performClick()
        composeRule.onNodeWithContentDescription("Agregar una nota").performClick()
        composeRule.onNodeWithContentDescription("Nota").performTextInput("Menú")
        composeRule.onNodeWithText("Listo").performClick()
        composeRule.tapOnceDrawn(hasContentDescription(PAD_CHIP))
        composeRule.waitUntilDrawn(hasText(SAVED))
    }

    private fun openThePad() {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Con qué: Yape") or hasContentDescription("Con qué: BCP"))
    }

    private fun undo() {
        composeRule.tapOnceDrawn(hasText(UNDO))
        composeRule.waitUntilDrawn(hasText(ASKS_AGAIN))
    }

    private fun movements(): List<Transaction> = runBlocking {
        host.get<TransactionRepository>().allInRange("2026-01-01", "2027-01-01").first()
    }

    private fun Transaction.withAmount(amount: Money): TransactionUpdate = TransactionUpdate(
        type = type,
        amount = amount,
        description = description,
        accountId = accountId,
        categoryId = categoryId,
        occurredAt = occurredAt,
    )

    private fun openApp() {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        }
    }
}
