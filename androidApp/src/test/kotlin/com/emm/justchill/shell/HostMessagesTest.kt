package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.RecoveringRead
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val UNREADABLE: String = "No pudimos leer tu data"
private const val UNSAVED: String = "Hubo un problema guardando tu data"
private const val UNREACHABLE: String = "Sin conexión — revisa tu internet"
private const val IMPORT_FAILED: String = "No pude importar el archivo — capaz está dañado."
private const val CATEGORY_CREATED: String = "Categoría «Zapatos» creada"
private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 2_000L
private const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 11_000L

@RunWith(RobolectricTestRunner::class)
class HostMessagesTest {

    private val backupRepository = FakeBackupRepository()
    private val documentPicker = DocumentPicker()
    private val balances: RecoveringRead<List<PersonBalance>> =
        RecoveringRead(emptyList<PersonBalance>()).apply { isReadable = true }

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<AccountRepository> { UnwritableAccountRepository() }
            factory<BackupRepository> { backupRepository }
            factory<LoanRepository> { RecoveringLoanRepository(balances) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a message still waiting its turn when the pad opens is read when the pad closes`() {
        openApp()
        failToReadCuentas()
        composeRule.tab("Más").performClick()
        failAnExport()
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()

        openThePad()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
    }

    @Test
    fun `an error the pad interrupted is read in full when the pad closes, and only once`() {
        openApp()
        composeRule.tab("Más").performClick()
        failAnExport()
        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()

        openThePad()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)
        openThePad()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
    }

    @Test
    fun `an import that fails after the pad opened leaves its save button uncovered and is read after it`() {
        openApp()
        composeRule.tab("Más").performClick()
        composeRule.openTheImportPicker()
        openThePad()

        composeRule.waitUntilTheHostReceives(IMPORT_FAILED) { documentPicker.pickUnreadable() }

        composeRule.onNodeWithText(IMPORT_FAILED).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.onNodeWithText(IMPORT_FAILED).assertIsDisplayed()
    }

    @Test
    fun `an error waits under any screen opened over it and is read on the way back`() {
        openApp()
        composeRule.tab("Más").performClick()
        failAnExport()

        composeRule.onNodeWithText("Categorías").performClick()
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
    }

    @Test
    fun `the error of a form leaves with its form instead of covering the pad`() {
        openApp()
        composeRule.tab("Cuentas").performClick()
        composeRule.tapOnceDrawn(hasText("Crear cuenta"))
        composeRule.onNodeWithText("Yape").performClick()
        composeRule.onNodeWithText("Crear cuenta").performClick()
        composeRule.onNodeWithText(UNSAVED).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Volver").performClick()

        openThePad()

        composeRule.onNodeWithText(UNSAVED).assertDoesNotExist()
    }

    @Test
    fun `visiting Cuentas again while its reads fail leaves one error, not a queue of them`() {
        openApp()
        failToReadCuentas()
        composeRule.tab("Más").performClick()
        composeRule.tab("Cuentas").performClick()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_THE_RETRIES_MILLIS)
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

        composeRule.waitUntilDrawn(hasText(CATEGORY_CREATED))
        composeRule.mainClock.advanceTimeBy(1_000L)

        composeRule.onNodeWithText(CATEGORY_CREATED).assertIsDisplayed()
    }

    private fun failToReadCuentas() {
        balances.isReadable = false
        composeRule.tab("Cuentas").performClick()
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_A_MESSAGE_MILLIS) {
            composeRule.onAllNodesWithText(UNREADABLE).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()
    }

    private fun failAnExport() {
        composeRule.askForAFullBackup()
        backupRepository.failExport(DomainException.NetworkUnavailable(IllegalStateException("offline")))
        composeRule.waitForIdle()
    }

    private fun openThePad() {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasText("Crea una cuenta primero"))
        composeRule.onNodeWithText("Crea una cuenta primero").assertIsDisplayed()
    }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
    }
}
