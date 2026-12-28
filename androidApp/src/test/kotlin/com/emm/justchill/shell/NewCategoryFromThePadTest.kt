package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class NewCategoryFromThePadTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a category created from the search of Más saves the movement once`() {
        openThePad()
        composeRule.onNodeWithContentDescription("5").performClick()
        openMore()
        composeRule.onNodeWithContentDescription("Buscar o crear").performTextInput("mascotas")
        composeRule.onNodeWithText("Crear «Mascotas»").performScrollTo().performClick()

        composeRule.waitUntilDrawn(hasText("Crear y guardar S/\u00A05.00"))
        composeRule.onNodeWithText("Crear y guardar S/\u00A05.00").performTouchInput { doubleClick() }

        composeRule.waitUntilDrawn(hasText("Guardaste S/\u00A05.00 en Mascotas"))
        val movement: Transaction = movements().single()
        assertEquals(Money(500L), movement.amount)
        assertEquals(categoryNamed("Mascotas").categoryId, movement.categoryId)
    }

    @Test
    fun `an income creates an income`() {
        openThePad()
        composeRule.onNodeWithText("Ingreso").performClick()
        composeRule.onNodeWithContentDescription("5").performClick()
        openMore()
        composeRule.onNodeWithContentDescription("Buscar o crear").performTextInput("alquiler")
        composeRule.onNodeWithText("Crear «Alquiler»").performScrollTo().performClick()

        composeRule.tapOnceDrawn(hasText("Crear y guardar S/\u00A05.00"))

        composeRule.waitUntilDrawn(hasText("Guardaste S/\u00A05.00 en Alquiler"))
        assertEquals(CategoryType.Income, categoryNamed("Alquiler").categoryType)
    }

    @Test
    fun `a category created without an amount asks for the amount`() {
        openThePad()
        openMore()
        composeRule.onNodeWithContentDescription("Buscar o crear").performTextInput("mascotas")
        composeRule.onNodeWithText("Crear «Mascotas»").performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Volver"))

        composeRule.tapOnceDrawn(hasText("Crear «Mascotas»"))

        composeRule.waitUntilDrawn(hasContentDescription("¿Cuánto fue?"))
        composeRule.onNodeWithContentDescription("¿Cuánto fue?").assertIsDisplayed()
        assertEquals(emptyList(), movements())
    }

    private fun openThePad() {
        runBlocking { host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape")) }
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Con qué: Yape"))
    }

    private fun openMore() {
        composeRule.onNodeWithContentDescription("Más categorías").performClick()
        composeRule.waitForIdle()
    }

    private fun movements(): List<Transaction> = runBlocking {
        host.get<TransactionRepository>().allInRange("2026-01-01", "2027-01-01").first()
    }

    private fun categoryNamed(name: String): Category = runBlocking {
        host.get<CategoryRepository>().all().first().single { category: Category -> category.name == name }
    }
}
