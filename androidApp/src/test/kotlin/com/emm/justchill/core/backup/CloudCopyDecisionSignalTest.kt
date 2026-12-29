package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.testing.FakeBackupAvailability
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudCopyDecisionSignalTest {

    @Test
    fun `a signed out device has no destination to disclose`() {
        assertFalse(cloudCopyAwaitsTheReader(SessionStatus.NotAuthenticated, UNDISCLOSED))
    }

    @Test
    fun `a session still resolving has no destination to disclose`() {
        assertFalse(cloudCopyAwaitsTheReader(SessionStatus.Initializing, UNDISCLOSED))
    }

    @Test
    fun `an account that acknowledged the destination is not pending`() {
        assertFalse(cloudCopyAwaitsTheReader(AUTHENTICATED, DISCLOSED))
    }

    @Test
    fun `an account that never acknowledged the destination is pending`() {
        assertTrue(cloudCopyAwaitsTheReader(AUTHENTICATED, UNDISCLOSED))
    }

    @Test
    fun `an account with copies still to decide about is pending`() {
        assertTrue(cloudCopyAwaitsTheReader(AUTHENTICATED, DISCLOSED.copy(isAwaitingCopyDecision = true)))
    }

    @Test
    fun `an available backup announces an undisclosed destination`() = runBlocking {
        val signal: CloudCopyDecisionSignal = signedInUndisclosedSignal(isAvailable = true)

        assertTrue(signal.isPending.first())
    }

    @Test
    fun `an unavailable backup never announces a destination it cannot upload to`() = runBlocking {
        val signal: CloudCopyDecisionSignal = signedInUndisclosedSignal(isAvailable = false)

        assertFalse(signal.isPending.first())
    }

    private fun signedInUndisclosedSignal(isAvailable: Boolean): CloudCopyDecisionSignal = CloudCopyDecisionSignal(
        getSessionStatus = GetSessionStatusUseCase(
            mockk<AuthRepository> { every { sessionStatus } returns flowOf(AUTHENTICATED) },
        ),
        backupController = mockk<BackupController> { every { health } returns MutableStateFlow(UNDISCLOSED) },
        backupAvailability = FakeBackupAvailability(isAvailable),
    )

    private companion object {

        val AUTHENTICATED = SessionStatus.Authenticated(AuthUser(userId = "user-1", email = "user@example.com"))

        val UNDISCLOSED: BackupHealth = BackupHealth.None.copy(canUploadToDestination = false)

        val DISCLOSED: BackupHealth = BackupHealth.None.copy(canUploadToDestination = true)
    }
}
