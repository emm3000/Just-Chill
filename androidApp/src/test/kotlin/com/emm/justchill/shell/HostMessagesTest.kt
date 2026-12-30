package com.emm.justchill.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val UNREADABLE: String = "No pudimos leer tu data"
private const val UNREACHABLE: String = "Sin conexión — revisa tu internet"
private const val UNREADABLE_FILE: String = "No pudimos leer ese archivo"
private const val CATEGORY_CREATED: String = "Categoría «Zapatos» creada"
private const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 11_000L

@RunWith(RobolectricTestRunner::class)
class HostMessagesTest {

    private val backupRepository = FakeBackupRepository()
    private val documentPicker = DocumentPicker()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = false) }
            factory<AccountRepository> { UnwritableAccountRepository() }
            factory<BackupRepository> { backupRepository }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var addShortcutTaps: Int by mutableIntStateOf(0)

    @Test
    fun `a message still waiting its turn when the pad opens is read when the pad closes`() {
        openApp()
        composeRule.openAjustes()
        failAnExport(DomainException.DatabaseReadError(IllegalStateException("disk I/O error"), isDefect = true))
        failAnExport()
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()

        openThePad()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)

        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
    }

    @Test
    fun `an error the pad interrupted is read in full when the pad closes, and only once`() {
        openApp()
        composeRule.openAjustes()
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
    fun `a file refused while the pad is open is told once the pad closes`() {
        val document = HeldDocument(id = "msf:1", json = null)
        openApp()
        composeRule.openAjustes()
        composeRule.openTheCopyPageFromAjustes()
        composeRule.openTheImportPicker()
        openThePad()

        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)

        composeRule.onNodeWithText(UNREADABLE_FILE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.waitUntilDrawn(hasText(UNREADABLE_FILE))
        composeRule.onNodeWithText(UNREADABLE_FILE).assertIsDisplayed()
    }

    @Test
    fun `an error stays in sight on a normal page opened over the one where it arrived`() {
        openApp()
        composeRule.openAjustes()
        failAnExport()

        composeRule.onNodeWithText("Categorías").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Nueva categoría"))

        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
    }

    @Test
    fun `a message not worth reading later is gone once a pad covered it`() {
        openApp()
        saveACategory()
        composeRule.waitUntilDrawn(hasText(CATEGORY_CREATED))

        openThePad()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Nueva categoría"))

        composeRule.onNodeWithText(CATEGORY_CREATED).assertDoesNotExist()
    }

    @Test
    fun `the message of a created category stays up when its form closes`() {
        openApp()
        saveACategory()

        composeRule.waitUntilDrawn(hasText(CATEGORY_CREATED))
        composeRule.mainClock.advanceTimeBy(1_000L)

        composeRule.onNodeWithText(CATEGORY_CREATED).assertIsDisplayed()
    }

    @Test
    fun `the message of a changed category is read when its form closes`() {
        openApp()
        saveACategory()
        composeRule.tapOnceDrawn(hasText("Zapatos") and hasClickAction())
        composeRule.typeTheName("Zapatillas")

        composeRule.onNodeWithText("Guardar cambios").performClick()

        composeRule.waitUntilDrawn(hasText("Cambios guardados"))
    }

    private fun saveACategory() {
        composeRule.openAjustes()
        composeRule.onNodeWithText("Categorías").performClick()
        composeRule.onNodeWithContentDescription("Nueva categoría").performClick()
        composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")
        composeRule.onNodeWithText("Crear «Zapatos»").performClick()
    }

    private fun failAnExport(
        failure: DomainException = DomainException.NetworkUnavailable(IllegalStateException("offline")),
    ) {
        composeRule.askForAFullBackup()
        backupRepository.failExport(failure)
        composeRule.waitForIdle()
    }

    private fun openThePad() {
        addShortcutTaps += 1
        composeRule.waitUntilDrawn(hasText("Crear cuenta"))
        composeRule.onNodeWithText("Crear cuenta").assertIsDisplayed()
    }

    private fun openApp() {
        composeRule.setContent {
            KoinIsolatedContext(host.app) {
                val action: String? = if (addShortcutTaps > 0) ACTION_ADD_TRANSACTION else null
                documentPicker.Provide {
                    AppNavHost(shortcut = ShortcutIntent(action = action), shortcutRequestId = addShortcutTaps)
                }
            }
        }
    }
}
