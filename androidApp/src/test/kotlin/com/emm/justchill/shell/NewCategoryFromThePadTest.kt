package com.emm.justchill.shell

import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasAnyAncestor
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
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.emm.justchill.core.database.category.DefaultCategoryRepository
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
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class NewCategoryFromThePadTest {

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<CategoryRepository> {
                HeldCategoryRepository(stored = DefaultCategoryRepository(get()), answer = createAnswer)
            }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var createAnswer: HeldAnswer = HeldAnswer().apply { release() }
    private var process: ViewModelStoreOwner by mutableStateOf(newProcess())
    private val restoration = StateRestorationTester(composeRule)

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

    @Test
    fun `a process that dies between the category and its movement leaves one of each`() {
        createAnswer = HeldAnswer()
        openThePad()
        composeRule.onNodeWithContentDescription("5").performClick()
        openMore()
        composeRule.onNodeWithContentDescription("Buscar o crear").performTextInput("mascotas")
        composeRule.onNodeWithText("Crear «Mascotas»").performScrollTo().performClick()
        composeRule.tapOnceDrawn(hasText("Crear y guardar S/\u00A05.00"))
        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            shadowOf(Looper.getMainLooper()).idle()
            createAnswer.isAwaited
        }
        assertEquals(emptyList(), movements())

        dieAndComeBack()
        composeRule.tapOnceDrawn(hasText("Crear y guardar S/\u00A05.00"))
        composeRule.waitUntilDrawn(hasText("Ya tienes una categoría con ese nombre", substring = true))
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Más categorías"))
        openMore()
        val chipInMore: SemanticsMatcher =
            hasContentDescription("Guardar S/\u00A05.00 en Mascotas") and hasAnyAncestor(isDialog())
        composeRule.waitUntilDrawn(chipInMore)
        composeRule.onNode(chipInMore).performClick()

        composeRule.waitUntilDrawn(hasText("Guardaste S/\u00A05.00 en Mascotas"))
        assertEquals(categoryNamed("Mascotas").categoryId, movements().single().categoryId)
    }

    private fun dieAndComeBack() {
        val dead: ViewModelStoreOwner = process
        process = newProcess()
        createAnswer = HeldAnswer().apply { release() }
        restoration.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { dead.viewModelStore.clear() }
    }

    private fun newProcess(): ViewModelStoreOwner = object : ViewModelStoreOwner {
        override val viewModelStore: ViewModelStore = ViewModelStore()
    }

    private fun openThePad() {
        runBlocking { host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape")) }
        restoration.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides process) {
                KoinIsolatedContext(host.app) { AppNavHost() }
            }
        }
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
