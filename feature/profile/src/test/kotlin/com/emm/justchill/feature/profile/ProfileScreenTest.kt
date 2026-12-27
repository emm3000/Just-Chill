package com.emm.justchill.feature.profile

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ProfileScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var acknowledgements: Int = 0

    @Test
    fun `the state of the backup is said once`() {
        val state: ProfileUiState =
            withCloudBackup(BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.None))
        render(state)

        composeRule.onAllNodesWithText(state.backupSentence).assertCountEquals(1)
    }

    @Test
    fun `the callout carries no action`() {
        val state: ProfileUiState = withCloudBackup(BackupRowUi.DisclosurePending)
        render(state)

        composeRule.onNodeWithText(state.backupSentence).assertHasNoClickAction()
    }

    @Test
    fun `the destination is accepted from its own row`() {
        render(withCloudBackup(BackupRowUi.DisclosurePending))

        composeRule.onNodeWithText(BACKUP_DESTINATION_DISCLOSURE_ACTION)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performScrollTo()
            .performClick()

        assertEquals(1, acknowledgements)
    }

    @Test
    fun `touching the text of the disclosure accepts nothing`() {
        render(withCloudBackup(BackupRowUi.DisclosurePending))

        composeRule.onNodeWithText(BACKUP_DESTINATION_DISCLOSURE).assertHasNoClickAction()
    }

    @Test
    fun `backing up waits in sight, disabled, until the destination is accepted`() {
        render(withCloudBackup(BackupRowUi.DisclosurePending))

        composeRule.onNodeWithText("Respaldar ahora").assertIsNotEnabled()
    }

    @Test
    fun `a phone where the cloud backup is off offers none of its actions`() {
        render(ProfileUiState(session = SessionUiState.SignedOut))

        for (label: String in listOf("Iniciar sesión", "Respaldar ahora", "Verificar respaldo")) {
            composeRule.onNodeWithText(label).assertDoesNotExist()
        }
    }

    private fun render(state: ProfileUiState) {
        composeRule.setContent {
            EmmTheme {
                ProfileScreen(state = state, onAcknowledgeBackupDestinationClick = { acknowledgements++ })
            }
        }
    }

    private fun withCloudBackup(row: BackupRowUi): ProfileUiState =
        signedInProfile.copy(backupRow = row, isCloudBackupAvailable = true)
}
