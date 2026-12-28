package com.emm.justchill.feature.profile

import org.junit.Test
import kotlin.test.assertEquals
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
    fun `where the cloud backup is off a signed-in session has no section`() {
        assertFalse(signedInProfile.hasIdentitySection)
    }

    @Test
    fun `the row names the email`() {
        assertEquals("qa@example.com", signedInProfile.identityLabel)
    }

    @Test
    fun `a session without an email is still named`() {
        assertEquals("Tu cuenta", ProfileUiState(session = SessionUiState.SignedIn(email = null)).identityLabel)
    }

    @Test
    fun `the row says what the session is for until an operation on it runs`() {
        for (op: ProfileOp in ProfileOp.entries - setOf(ProfileOp.SigningOut, ProfileOp.DeletingAccount)) {
            assertEquals("Solo sirve para tu copia", signedInProfile.copy(op = op).identityLine, "$op")
        }
        assertEquals("Cerrando sesión…", signedInProfile.copy(op = ProfileOp.SigningOut).identityLine)
        assertEquals("Eliminando…", signedInProfile.copy(op = ProfileOp.DeletingAccount).identityLine)
    }
}
