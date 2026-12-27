package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val UNREADABLE: String = "Hubo un problema guardando tu data"
private const val UNREACHABLE: String = "Sin conexión — revisa tu internet"
private const val CATEGORY_CREATED: String = "Categoría «Zapatos» creada"
private const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 11_000L

@RunWith(RobolectricTestRunner::class)
class HostMessagesTest {

    private val backupRepository = FakeBackupRepository()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupRepository> { backupRepository }
            factory<TransactionStatsRepository> { UnreadableTransactionStatsRepository() }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `no message left by a tab covers the pad, not even one that was waiting its turn`() {
        openApp()
        composeRule.tab("Reporte").performClick()
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()
        composeRule.tab("Más").performClick()
        failAnExport(DomainException.NetworkUnavailable(IllegalStateException("offline")))
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()

        composeRule.onNodeWithText("Crea una cuenta primero").assertIsDisplayed()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
    }

    @Test
    fun `visiting Reporte again while its reads fail leaves one error, not a queue of them`() {
        openApp()
        composeRule.tab("Reporte").performClick()
        composeRule.tab("Cuentas").performClick()
        composeRule.tab("Reporte").performClick()
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)

        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
    }

    @Test
    fun `the message of a created category stays up when its form closes`() {
        openApp()
        composeRule.tab("Más").performClick()
        composeRule.onNodeWithText("Categorías").performClick()
        composeRule.onNodeWithContentDescription("Nueva categoría").performClick()
        composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")
        composeRule.onNodeWithText("Crear «Zapatos»").performClick()

        composeRule.waitUntil { composeRule.onAllNodesWithText(CATEGORY_CREATED).fetchSemanticsNodes().isNotEmpty() }
        composeRule.mainClock.advanceTimeBy(1_000L)

        composeRule.onNodeWithText(CATEGORY_CREATED).assertIsDisplayed()
    }

    private fun failAnExport(cause: Exception) {
        composeRule.onNodeWithText("Exportar mi data").performClick()
        composeRule.onNodeWithText("Respaldo completo").performClick()
        composeRule.waitForIdle()
        backupRepository.failExport(cause)
        composeRule.waitForIdle()
    }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }
}
