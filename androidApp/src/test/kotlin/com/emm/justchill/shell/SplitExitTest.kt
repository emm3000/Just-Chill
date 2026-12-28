package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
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

    private val splitDone: SemanticsMatcher = hasText(
        "Repartiste ${CURRENCY_PREFIX}18.00. Te deben ${CURRENCY_PREFIX}9.00",
    )
    private val spendGone: SemanticsMatcher = hasText("Ese gasto ya no está")
    private val editForm: SemanticsMatcher = hasContentDescription("Borrar gasto")

    @Before
    fun openTheApp() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }

    @Test
    fun `a split done from Resumen leaves its category open there`() {
        openTheSplitFromItsCategory()

        composeRule.splitWith("Ana")

        composeRule.waitUntilDrawn(splitDone)
        composeRule.tab("Inicio").assertIsSelected()
        composeRule.tab("Resumen").performClick()
        composeRule.waitUntilDrawn(hasText("En agosto"))
        composeRule.onNode(editForm).assertDoesNotExist()
    }

    @Test
    fun `a split of a spend that is gone leaves its category open in Resumen`() {
        openTheSplitFromItsCategory()
        runBlocking { host.get<TransactionUndoRepository>().deleteWithUndo(TransactionId("menu")) }

        composeRule.waitUntilDrawn(spendGone)
        composeRule.tab("Inicio").assertIsSelected()
        composeRule.tab("Resumen").performClick()
        composeRule.waitUntilDrawn(hasText("En agosto"))
        composeRule.onNode(editForm).assertDoesNotExist()
    }

    @Test
    fun `a split done from Inicio leaves it open`() {
        composeRule.openFromInicio("Menú")
        composeRule.openTheSplit()

        composeRule.splitWith("Ana")

        composeRule.waitUntilDrawn(splitDone)
        composeRule.tab("Inicio").assertIsSelected()
        composeRule.onNode(editForm).assertDoesNotExist()
    }

    private fun openTheSplitFromItsCategory() {
        composeRule.tab("Resumen").performClick()
        composeRule.tapOnceDrawn(hasText("Sin categoría") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Menú") and hasClickAction())
        composeRule.openTheSplit()
    }
}
