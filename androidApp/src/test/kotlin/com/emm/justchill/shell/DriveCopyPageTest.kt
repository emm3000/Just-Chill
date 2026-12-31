package com.emm.justchill.shell

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.GoogleScreen
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeDriveCopies
import com.emm.justchill.feature.profile.drive.GoogleDriveAccess
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val CONNECT: String = "Conectar Google"

@RunWith(RobolectricTestRunner::class)
class DriveCopyPageTest {

    private val google = GoogleScreen()
    private val drive = FakeDriveCopies()
    private val windowOfGoogle = DocumentPicker()
    private var isAvailable: Boolean = true

    @get:Rule(order = 0)
    val host = AppHostRule(
        module {
            single<GoogleDriveAccess> { google }
            single<DriveCopies> { drive }
            single<BackupAvailability> { FakeBackupAvailability(isAvailable) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the permission given on the screen of Google turns copies on, whatever code it closes with`() {
        runBlocking { host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape")) }
        openThePage()
        composeRule.onNodeWithText(CONNECT).performClick()
        composeRule.waitUntilOpen(windowOfGoogle)
        assertFalse(host.get<DriveCopyMemory>().isOn)

        google.isPermissionGiven = true
        composeRule.runOnUiThread { windowOfGoogle.cancel() }

        composeRule.waitUntilDrawn(hasText("Guardar ahora") and hasClickAction())
        assertTrue(host.get<DriveCopyMemory>().isOn)
        composeRule.waitUntil(timeoutMillis = 10_000) { drive.names.size == 1 }
    }

    @Test
    fun `the screen of Google closed without the permission leaves copies off`() {
        openThePage()
        composeRule.onNodeWithText(CONNECT).performClick()
        composeRule.waitUntilOpen(windowOfGoogle)

        composeRule.runOnUiThread { windowOfGoogle.cancel() }

        composeRule.waitUntilDrawn(hasText(CONNECT) and hasClickAction())
        assertFalse(host.get<DriveCopyMemory>().isOn)
        assertEquals(1, windowOfGoogle.openings)
    }

    @Test
    fun `where copies are not available Ajustes has no row and Google is asked nothing`() {
        isAvailable = false
        openAjustes()
        composeRule.waitUntilStill(hasText("Traer una copia"))

        composeRule.onNodeWithText("Copia en Google Drive").assertDoesNotExist()
        assertEquals(0, drive.requestCount)
    }

    private fun openThePage() {
        openAjustes()
        composeRule.waitUntilStill(hasText("Copia en Google Drive"))
        composeRule.onNodeWithText("Copia en Google Drive").performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText(CONNECT))
    }

    private fun openAjustes() {
        composeRule.setContent { KoinIsolatedContext(host.app) { windowOfGoogle.Provide { AppNavHost() } } }
        composeRule.openAjustes()
    }
}
