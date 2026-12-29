package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.feature.transaction.AddTransactionRoute
import kotlinx.coroutines.CompletableDeferred
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters

@RunWith(ParameterizedRobolectricTestRunner::class)
class SheetOpenedBeforeALatePageTest(private val gapMillis: Long) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val undoWrite: CompletableDeferred<Unit> = CompletableDeferred()
    private val undoButton: SemanticsMatcher = control("Deshacer")
    private val monthTitle: SemanticsMatcher = control("Agosto")

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilOnInicio(movementRow("Menú"))
        val notice = UndoNotice("Guardaste S/ 18.00 en Comida", AddTransactionRoute()) { undoWrite.await() }
        composeRule.runOnIdle { host.get<UndoNoticeHolder>().show(notice, sentFrom = AddTransactionRoute()) }
    }

    @Test
    fun `the months of Inicio are closed on the way back from the pad that Deshacer opens`() {
        composeRule.waitUntilStill(undoButton)
        composeRule.waitUntilStill(monthTitle)

        composeRule.tapThePageTwice(TwoControls(first = undoButton, second = monthTitle), gapMillis)
        undoWrite.complete(Unit)
        composeRule.waitUntilStill(hasContentDescription("Sin monto"))
        composeRule.onNode(hasContentDescription("Cerrar")).performClick()

        composeRule.assertNoSheetIsOpenOver(monthTitle)
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms")
        fun gaps(): List<Long> = listOf(0L, 16L, 65L)
    }
}
