package com.emm.justchill.feature.profile

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupActionsTest {

    @Test
    fun `backing up runs only signed in, idle, with the destination acknowledged`() {
        assertTrue(signedInProfile.copy(backupRow = BackupRowUi.UpToDate(0)).canBackUpNow)
        assertFalse(ProfileUiState(session = SessionUiState.SignedOut).canBackUpNow)
        assertFalse(ProfileUiState(session = SessionUiState.Initializing).canBackUpNow)
        assertFalse(signedInProfile.copy(backupRow = BackupRowUi.DisclosurePending).canBackUpNow)
        for (runningOp: ProfileOp in ProfileOp.entries - ProfileOp.None) {
            assertFalse(signedInProfile.copy(op = runningOp).canBackUpNow, "$runningOp")
        }
    }

    @Test
    fun `the cloud backup actions run only signed in and idle`() {
        assertTrue(signedInProfile.cloudBackupActionsEnabled)
        assertFalse(ProfileUiState(session = SessionUiState.SignedOut).cloudBackupActionsEnabled)
        assertFalse(ProfileUiState(session = SessionUiState.Initializing).cloudBackupActionsEnabled)
        for (runningOp: ProfileOp in ProfileOp.entries - ProfileOp.None) {
            assertFalse(signedInProfile.copy(op = runningOp).cloudBackupActionsEnabled, "$runningOp")
        }
    }

    @Test
    fun `verifying does not wait for the destination disclosure`() {
        assertTrue(signedInProfile.copy(backupRow = BackupRowUi.DisclosurePending).cloudBackupActionsEnabled)
    }

    @Test
    fun `the destination disclosure shows only while it is pending`() {
        assertTrue(signedInProfile.copy(backupRow = BackupRowUi.DisclosurePending).showsBackupDestinationDisclosure)
        assertFalse(signedInProfile.copy(backupRow = BackupRowUi.BackingUp).showsBackupDestinationDisclosure)
        assertFalse(signedInProfile.copy(backupRow = BackupRowUi.UpToDate(0)).showsBackupDestinationDisclosure)
        assertFalse(ProfileUiState(backupRow = BackupRowUi.NeedsAccount).showsBackupDestinationDisclosure)
    }

    @Test
    fun `the row says it is verifying only while a verification is in flight`() {
        val upToDate: ProfileUiState = signedInProfile.copy(backupRow = BackupRowUi.UpToDate(0))

        assertEquals("Verificando…", upToDate.copy(op = ProfileOp.VerifyingBackup).backupLine)
        assertEquals("La última, hoy", upToDate.copy(op = ProfileOp.Exporting).backupLine)
    }
}
