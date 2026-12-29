package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.feature.home.HomeRoute
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val SAVED: String = "Guardaste S/ 18.00 en Comida"
private const val UNDO_FAILED: String = "No se pudo deshacer"

@RunWith(RobolectricTestRunner::class)
class NoticeOverAPinnedButtonTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val undo: CompletableDeferred<Unit> = CompletableDeferred()
    private val useThisLimit: SemanticsMatcher = hasText("Usar este límite")

    @Test
    fun `the notice with Deshacer ends when the limit page opens`() {
        openInicioWithANotice()

        openTheLimitFromTheOffer()

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `a message that arrives over the limit page is read on the way back`() {
        openInicioWithANotice()
        composeRule.onNodeWithText("Deshacer").performClick()
        openTheLimitFromTheOffer()

        undo.completeExceptionally(IllegalStateException("the ledger is locked"))
        composeRule.waitForIdle()

        composeRule.onNodeWithText(UNDO_FAILED).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitUntilDrawn(hasText(UNDO_FAILED))
        composeRule.onNodeWithText(UNDO_FAILED).assertIsDisplayed()
    }

    @Test
    fun `the notice with Deshacer ends when a debt opens`() {
        openInicioWithANotice()

        composeRule.openTheDebt()
        composeRule.waitUntilDrawn(hasContentDescription("Borrar deuda"))

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `the notice with Deshacer ends when a payment opens`() {
        openInicioWithANotice()

        composeRule.openThePayment()
        composeRule.waitUntilDrawn(hasContentDescription("Borrar pago"))

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `the notice with Deshacer ends when a category opens`() {
        openInicioWithANotice()

        composeRule.openTheCategory()
        composeRule.waitUntilDrawn(hasText("Borrar categoría"))

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `the notice with Deshacer stays over a page with no pinned button`() {
        openInicioWithANotice()

        composeRule.openCategorias()
        composeRule.waitUntilDrawn(hasText("Comida") and hasClickAction())

        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
    }

    private fun openInicioWithANotice() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilDrawn(hasText("Poner un límite"))
        composeRule.runOnIdle {
            host.get<UndoNoticeHolder>().show(UndoNotice(SAVED, undo = undo::await), sentFrom = HomeRoute)
        }
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
    }

    private fun openTheLimitFromTheOffer() {
        composeRule.onNodeWithText("Poner un límite").performScrollTo().performClick()
        composeRule.waitUntilDrawn(useThisLimit)
        composeRule.waitForIdle()
    }
}
