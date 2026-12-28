package com.emm.justchill.feature.profile

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ProfileSheetsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var pressed: List<String> = emptyList()

    @Test
    fun `the destination is accepted from its own button`() {
        renderBackup(BackupRowUi.DisclosurePending)

        composeRule.onNodeWithText(BACKUP_DESTINATION_DISCLOSURE_ACTION).performClick()

        assertEquals(listOf("acknowledge"), pressed)
    }

    @Test
    fun `touching the text of the disclosure accepts nothing`() {
        renderBackup(BackupRowUi.DisclosurePending)

        composeRule.onNodeWithText(BACKUP_DESTINATION_DISCLOSURE).assertHasNoClickAction()
    }

    @Test
    fun `backing up waits in sight, disabled, until the destination is accepted`() {
        renderBackup(BackupRowUi.DisclosurePending)

        composeRule.onNodeWithText("Hacer una copia ahora").assertIsNotEnabled()
    }

    @Test
    fun `an accepted destination is not asked for again`() {
        renderBackup(BackupRowUi.UpToDate(0))

        composeRule.onNodeWithText(BACKUP_DESTINATION_DISCLOSURE_ACTION).assertDoesNotExist()
        composeRule.onNodeWithText("Hacer una copia ahora").assertIsEnabled()
    }

    @Test
    fun `each button of the cloud copy asks for its own operation`() {
        renderBackup(BackupRowUi.UpToDate(0))

        composeRule.onNodeWithText("Hacer una copia ahora").performClick()
        composeRule.onNodeWithText("Verificar respaldo").performClick()

        assertEquals(listOf("back up", "verify"), pressed)
    }

    @Test
    fun `each button of the account asks for its own operation`() {
        render(signedInProfile.copy(isCloudBackupAvailable = true, dialog = ProfileDialog.Identity))

        composeRule.onNodeWithText("Cerrar sesión").performClick()
        composeRule.onNodeWithText("Eliminar cuenta").performClick()

        assertEquals(listOf("sign out", "delete"), pressed)
    }

    private fun renderBackup(row: BackupRowUi) {
        render(signedInProfile.copy(backupRow = row, isCloudBackupAvailable = true, dialog = ProfileDialog.Backup))
    }

    private fun render(state: ProfileUiState) {
        composeRule.setContent {
            EmmTheme {
                ProfileScreen(
                    state = state,
                    onAcknowledgeBackupDestinationClick = { pressed += "acknowledge" },
                    onBackUpNowClick = { pressed += "back up" },
                    onVerifyBackupClick = { pressed += "verify" },
                    onSignOutClick = { pressed += "sign out" },
                    onDeleteAccountClick = { pressed += "delete" },
                )
            }
        }
        composeRule.waitForIdle()
    }
}
