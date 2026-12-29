package com.emm.justchill.feature.profile

import com.emm.justchill.feature.profile.identity.SessionUiState
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IdentityRowTest {

    private val withCloudBackup: ProfileUiState = signedInProfile.copy(isCloudBackupAvailable = true)

    @Test
    fun `only a session that ended is asked to sign in`() {
        assertTrue(withCloudBackup.copy(session = SessionUiState.SignedOut).shouldAskToSignIn)
        assertFalse(withCloudBackup.shouldAskToSignIn)
        assertFalse(withCloudBackup.copy(session = SessionUiState.Initializing).shouldAskToSignIn)
    }

    @Test
    fun `where the cloud backup is off nobody is asked to sign in`() {
        assertFalse(ProfileUiState(session = SessionUiState.SignedOut).shouldAskToSignIn)
    }

    @Test
    fun `only a signed-in session has a section of its own`() {
        assertTrue(withCloudBackup.hasIdentitySection)
        assertFalse(withCloudBackup.copy(session = SessionUiState.SignedOut).hasIdentitySection)
        assertFalse(withCloudBackup.copy(session = SessionUiState.Initializing).hasIdentitySection)
    }

    @Test
    fun `where the cloud backup is off a signed-in session keeps its section`() {
        assertTrue(signedInProfile.hasIdentitySection)
    }

    @Test
    fun `where the cloud backup is off nobody else has a section`() {
        assertFalse(ProfileUiState(session = SessionUiState.SignedOut).hasIdentitySection)
        assertFalse(ProfileUiState(session = SessionUiState.Initializing).hasIdentitySection)
    }
}
