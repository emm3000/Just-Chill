package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class SplitExitTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val splitDone: SemanticsMatcher = hasText("Tu gasto quedó en ${CURRENCY_PREFIX}9.00 y anoté 1 préstamo")
    private val spendGone: SemanticsMatcher = hasText("Ese gasto ya no existe")
    private val editForm: SemanticsMatcher = hasContentDescription("Borrar gasto")

    @Before
    fun openTheApp() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }

    @Test
    fun `a split done from Resumen leaves its category open there`() {
        openTheSplitFromItsCategory()

        splitWithAna()

        composeRule.waitUntilDrawn(splitDone)
        composeRule.tab("Movimientos").assertIsSelected()
        composeRule.tab("Reporte").performClick()
        composeRule.waitUntilDrawn(hasText("En agosto"))
        composeRule.onNode(editForm).assertDoesNotExist()
    }

    @Test
    fun `a split of a spend that is gone leaves its category open in Resumen`() {
        openTheSplitFromItsCategory()
        runBlocking { host.get<TransactionRepository>().delete(TransactionId("menu")) }

        splitWithAna()

        composeRule.waitUntilDrawn(spendGone)
        composeRule.tab("Movimientos").assertIsSelected()
        composeRule.tab("Reporte").performClick()
        composeRule.waitUntilDrawn(hasText("En agosto"))
        composeRule.onNode(editForm).assertDoesNotExist()
    }

    @Test
    fun `a split done from Movimientos leaves its list open`() {
        composeRule.tapOnceDrawn(hasContentDescription("Menú,", substring = true))
        openTheSplit()

        splitWithAna()

        composeRule.waitUntilDrawn(splitDone)
        composeRule.tab("Movimientos").assertIsSelected()
        composeRule.onNode(editForm).assertDoesNotExist()
    }

    private fun openTheSplitFromItsCategory() {
        composeRule.tab("Reporte").performClick()
        composeRule.tapOnceDrawn(hasText("Sin categoría") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Menú") and hasClickAction())
        openTheSplit()
    }

    private fun openTheSplit() {
        composeRule.waitUntilDrawn(editForm)
        val split: SemanticsMatcher = hasText("Repartir") and hasClickAction()
        composeRule.waitUntilDrawn(split)
        composeRule.onNode(split).performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasSetTextAction() and hasContentDescription("Nombre de la persona"))
    }

    private fun splitWithAna() {
        composeRule.onNode(hasSetTextAction()).performTextInput("Ana")
        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.tapOnceDrawn(hasText("Repartir el gasto") and hasClickAction())
    }
}
