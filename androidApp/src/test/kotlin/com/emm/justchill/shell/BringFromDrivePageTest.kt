package com.emm.justchill.shell

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.GoogleScreen
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.backup.LiveLedger
import com.emm.justchill.core.preferences.AppPreferences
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

private const val LANDED: String =
    "Volvió tu copia del 15 de agosto. Este teléfono ahora guarda sus copias en tu Drive"

@RunWith(RobolectricTestRunner::class)
class BringFromDrivePageTest {

    private val google = GoogleScreen().apply { isPermissionGiven = true }
    private val drive = FakeDriveCopies()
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
    fun `a copy from Drive replaces the phone, says that copies are on and leaves the next one waiting`() {
        keepACopyWith("Yape")
        runBlocking { host.get<AccountRepository>().create(AccountUpsert(AccountId("plin"), "Plin")) }
        host.get<DriveCopyMemory>().turnOff()
        openAjustes()
        composeRule.openTheCopyPageFromAjustes()

        composeRule.onNodeWithText("Desde Google Drive").performClick()
        composeRule.tapOnceDrawn(hasText("15 ago, 10:00") and hasText("De este teléfono") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Reemplazar todo") and hasClickAction())

        composeRule.waitUntilDrawn(hasText(LANDED))
        assertEquals(listOf("Yape"), accountNames())
        assertTrue(host.get<DriveCopyMemory>().isOn)
        assertTrue(runBlocking { host.get<LedgerCopier>().isCopyPending() })
    }

    @Test
    fun `where copies are not available Ajustes offers only the file and Google is asked nothing`() {
        isAvailable = false
        openAjustes()
        composeRule.openTheCopyPageFromAjustes()

        assertNothingIsOfDrive()
    }

    @Test
    fun `where copies are not available the welcome page offers only the file and Google is asked nothing`() {
        isAvailable = false
        host.get<AppPreferences>().firstLaunchSeen = false
        showTheApp()
        composeRule.onNodeWithText("Ya tengo una copia").performClick()
        composeRule.waitUntilStill(hasText("Desde un archivo"))

        assertNothingIsOfDrive()
    }

    private fun assertNothingIsOfDrive() {
        composeRule.onAllNodesWithText("Drive", substring = true).assertCountEquals(0)
        assertEquals(0, drive.requestCount)
        assertFalse(host.get<DriveCopyMemory>().isOn)
    }

    private fun keepACopyWith(account: String): Unit = runBlocking {
        host.get<AccountRepository>().create(AccountUpsert(AccountId(account), account))
        host.get<DriveCopyMemory>().turnOn()
        host.get<LedgerCopier>().copyNow()
    }

    private fun accountNames(): List<String> =
        runBlocking { host.get<LiveLedger>().export() }.accounts.map { account -> account.name }

    private fun openAjustes() {
        showTheApp()
        composeRule.openAjustes()
    }

    private fun showTheApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }
}
