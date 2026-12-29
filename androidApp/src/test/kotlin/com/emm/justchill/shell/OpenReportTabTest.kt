package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class OpenReportTabTest {

    private val reportReads = OpenReportReads()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            factory<TransactionRepository> {
                ReportReadCountingRepository(
                    DefaultTransactionRepository(get()),
                    reportReads,
                )
            }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val emptyLedger: SemanticsMatcher = hasText("Aún no hay qué resumir")
    private val figure: SemanticsMatcher = hasText("Gastaste", substring = true)

    @Before
    fun openReporte() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.tab("Resumen").performClick()
        composeRule.waitUntilDrawn(figure)
    }

    @Test
    fun `a movement brought back over Reporte is counted again`() {
        val undo: Undo = runBlocking { host.get<TransactionUndoRepository>().deleteWithUndo(TransactionId("menu")) }
        composeRule.waitUntilDrawn(emptyLedger)

        runBlocking { undo() }

        composeRule.waitUntilDrawn(figure)
    }

    @Test
    fun `leaving Reporte stops its read`() {
        assertTrue(reportReads.count > 0)

        composeRule.tab("Deudas").performClick()

        composeRule.waitUntil(HOST_WAIT_MILLIS) { reportReads.count == 0 }
    }
}
