package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.Transactions
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val UNDO: String = "Deshacer"
private const val DELETED: String = "Borraste Almuerzo, S/\u00A018.00"

@RunWith(RobolectricTestRunner::class)
class EditMovementTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val lunchId: TransactionId = TransactionId("lunch")
    private val lunch = TransactionInsert(
        type = TransactionType.Spend,
        amount = Money(1_800L),
        description = "Almuerzo",
        categoryId = CategoryId("food"),
        occurredAt = LocalDateTime(2026, Month.AUGUST, 14, 13, 45),
        accountId = AccountId("yape"),
    )
    private val deleteButton: SemanticsMatcher = hasContentDescription("Borrar gasto")
    private val splitButton: SemanticsMatcher = hasText("Repartir") and hasClickAction()
    private val saveButton: SemanticsMatcher = hasText("Guardar cambios")

    @Before
    fun openTheLunch() {
        runBlocking {
            host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape"))
            val food = CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)
            host.get<CategoryRepository>().create(food)
            host.get<CategoryRepository>().create(
                CategoryUpsert(CategoryId("salary"), "Sueldo", "wallet", "green", CategoryType.Income),
            )
            host.get<TransactionRepository>().create(lunchId, lunch)
        }
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openFromInicio("Almuerzo")
        composeRule.waitUntilDrawn(deleteButton)
        composeRule.waitForIdle()
    }

    @Test
    fun `Deshacer brings the same row back`() {
        val before: Transactions = storedLunch()
        composeRule.onNode(deleteButton).performClick()
        composeRule.waitUntilDrawn(hasText(DELETED))
        composeRule.waitUntilDrawn(hasText("Todavía no anotas nada"))
        composeRule.onNode(movementRow("Almuerzo")).assertDoesNotExist()

        composeRule.tapOnceDrawn(hasText(UNDO))
        composeRule.waitUntilOnInicio(movementRow("Almuerzo"))

        val back: Transactions = storedLunch()
        assertEquals(before, back.copy(updatedAt = before.updatedAt, syncState = before.syncState))
        composeRule.onNode(deleteButton).assertDoesNotExist()
    }

    @Test
    fun `Repartir tapped twice leaves one page to go back from`() {
        listOf(16L, 100L, 180L).forEach { gapMillis: Long ->
            composeRule.onNode(splitButton).performScrollTo()
            tapTwice(splitButton, gapMillis)
            composeRule.onNode(splitButton).assertDoesNotExist()

            composeRule.onNode(hasContentDescription("Volver")).performClick()
            composeRule.waitForIdle()

            composeRule.onNode(splitButton).assertIsDisplayed()
        }
    }

    @Test
    fun `a category of the other type moves the balance`() {
        assertEquals(Money(-1_800L), balance())

        composeRule.onNode(hasText("En qué")).performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText("Sueldo"))
        composeRule.onNode(hasText("Sueldo")).performScrollTo().performClick()
        composeRule.tapOnceDrawn(saveButton)
        composeRule.waitUntilDrawn(hasText("Cambios guardados"))

        assertEquals(Money(1_800L), balance())
        assertEquals(
            lunch.copy(type = TransactionType.Income, categoryId = CategoryId("salary")),
            runBlocking { checkNotNull(host.get<TransactionRepository>().find(lunchId)) }.asInsert(),
        )
    }

    @Test
    fun `a category created from the page is picked without a save`() {
        composeRule.onNode(hasText("En qué")).performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Nueva categoría"))
        composeRule.onNode(hasContentDescription("Nueva categoría")).performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText("ej. Comida"))
        composeRule.onNode(hasText("ej. Comida")).performTextInput("Mascotas")
        composeRule.tapOnceDrawn(hasText("Crear «Mascotas»"))

        composeRule.waitUntilDrawn(saveButton)

        composeRule.onNode(hasText("Mascotas")).assertExists()
        assertEquals("food", storedLunch().categoryId)
    }

    @Test
    fun `a change made elsewhere reaches the page`() {
        composeRule.onNode(hasText("S/\u00A018.00")).assertIsDisplayed()

        runBlocking {
            host.get<TransactionRepository>().update(
                lunchId,
                TransactionUpdate(
                    type = lunch.type,
                    amount = Money(2_500L),
                    description = lunch.description,
                    accountId = lunch.accountId,
                    categoryId = lunch.categoryId,
                    occurredAt = lunch.occurredAt,
                ),
            )
        }

        composeRule.waitUntilDrawn(hasText("S/\u00A025.00"))
    }

    @Test
    fun `a movement deleted elsewhere leaves a page that says so`() {
        runBlocking { host.get<TransactionUndoRepository>().deleteWithUndo(lunchId) }

        composeRule.waitUntilDrawn(hasText("Este movimiento ya no está"))
        composeRule.onNode(deleteButton).assertDoesNotExist()
    }

    private fun tapTwice(target: SemanticsMatcher, gapMillis: Long) {
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(target).performClick()
        composeRule.mainClock.advanceTimeBy(gapMillis)
        composeRule.onNode(target).performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    private fun balance(): Money = runBlocking { host.get<TransactionRepository>().observeTotals().first().balance }

    private fun storedLunch(): Transactions =
        host.get<JustChillDatabase>().transactionsQueries.find(lunchId.value).executeAsOne()

    private fun Transaction.asInsert(): TransactionInsert = TransactionInsert(
        type = type,
        amount = amount,
        description = description,
        categoryId = categoryId,
        occurredAt = occurredAt,
        accountId = accountId,
    )
}
